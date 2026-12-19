package com.shiguang.mall.recommend;

import com.shiguang.mall.recommend.RecModels.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 在线推荐核心：四路召回、归一化与权重分摊、过滤、融合排序、多样性重排、新品探索与理由映射。
 * 全部为纯函数（不访问数据库/网络），便于单元测试与离线评测复用。
 */
public final class RecEngine {
    public static final List<String> CHANNELS = List.of("itemcf", "content", "preference", "hot");

    private RecEngine() {}

    public static String stageOf(int effectiveBehaviorCount, Params params) {
        if (effectiveBehaviorCount <= 0) return "COLD";
        if (effectiveBehaviorCount <= params.sparseMax()) return "SPARSE";
        return "MATURE";
    }

    public static String reasonText(String code) {
        return switch (code) {
            case "SIMILAR_BEHAVIOR" -> "基于相似商品为你推荐";
            case "CART_COOCCUR" -> "买了又买的好物";
            case "CONTENT_SIMILAR" -> "与你近期喜欢的商品相似";
            case "COLD_START_PREF" -> "根据你选择的偏好推荐";
            case "PREFERENCE_CATEGORY" -> "符合你的偏好分类";
            case "HOT_CATEGORY" -> "同类热销";
            case "HOT_GLOBAL" -> "大家都在买";
            case "NEW_EXPLORE" -> "发现新品";
            case "AI_FILTER" -> "符合你的需求筛选条件";
            default -> "为你推荐";
        };
    }

    public static List<RecCandidate> recommend(RecContext ctx) {
        Map<Long, ProductFeature> byId = new LinkedHashMap<>();
        for (ProductFeature p : ctx.sellable()) byId.put(p.id(), p);
        if (byId.isEmpty() || ctx.size() <= 0) return List.of();
        Params params = ctx.config().params();
        String stage = stageOf(ctx.effectiveBehaviorCount(), params);
        ChannelWeights baseW = ctx.config().stageWeights().forStage(stage);

        Map<Long, Double> seeds = buildSeeds(ctx, stage);

        Map<String, Map<Long, Double>> raw = new LinkedHashMap<>();
        Map<Long, Double> cfScores = new HashMap<>();
        for (Map.Entry<Long, Double> seed : seeds.entrySet()) {
            Map<Long, SimScores> neighbors = ctx.similarities().getOrDefault(seed.getKey(), Map.of());
            for (Map.Entry<Long, SimScores> ne : neighbors.entrySet()) {
                if (ne.getValue().cf() > 0 && byId.containsKey(ne.getKey())) {
                    cfScores.merge(ne.getKey(), seed.getValue() * ne.getValue().cf(), Double::sum);
                }
            }
        }
        raw.put("itemcf", topK(cfScores, 200));

        Map<Long, Double> contentScores = new HashMap<>();
        for (Map.Entry<Long, Double> seed : seeds.entrySet()) {
            Map<Long, SimScores> neighbors = ctx.similarities().getOrDefault(seed.getKey(), Map.of());
            for (Map.Entry<Long, SimScores> ne : neighbors.entrySet()) {
                if (ne.getValue().content() > 0 && byId.containsKey(ne.getKey())) {
                    contentScores.merge(ne.getKey(), seed.getValue() * ne.getValue().content(), Double::sum);
                }
            }
        }
        raw.put("content", topK(contentScores, 200));

        PrefResult pref = preferenceScores(ctx, byId.values());
        raw.put("preference", pref.available() ? topK(pref.scores(), 200) : new HashMap<>());

        Map<Long, Double> hotRaw = new HashMap<>();
        for (ProductFeature p : ctx.sellable()) {
            double h = ctx.hotScores().getOrDefault(p.id(), 0.0);
            if (h > 0) hotRaw.put(p.id(), h);
        }
        raw.put("hot", topK(hotRaw, 200));

        Map<String, Map<Long, Double>> normalized = new HashMap<>();
        Set<String> available = new LinkedHashSet<>();
        for (String ch : CHANNELS) {
            Map<Long, Double> scores = raw.get(ch);
            double max = positiveMax(scores);
            if (max > 0) {
                available.add(ch);
                Map<Long, Double> norm = new HashMap<>();
                for (Map.Entry<Long, Double> e : scores.entrySet()) {
                    double v = Math.max(0, e.getValue()) / max;
                    if (v > 0) norm.put(e.getKey(), v);
                }
                normalized.put(ch, norm);
            }
        }

        if (available.isEmpty()) {
            return fallback(ctx, byId, stage);
        }

        double availBaseSum = 0;
        for (String ch : available) availBaseSum += Math.max(0, baseW.get(ch));
        Map<String, Double> effectiveWeights = new HashMap<>();
        for (String ch : available) {
            double w = availBaseSum > 0 ? Math.max(0, baseW.get(ch)) / availBaseSum : 1.0 / available.size();
            effectiveWeights.put(ch, w);
        }

        Set<Long> union = new LinkedHashSet<>();
        for (String ch : available) union.addAll(normalized.get(ch).keySet());

        List<Scored> scored = new ArrayList<>();
        for (Long pid : union) {
            if (!byId.containsKey(pid) || !passesFilter(pid, byId.get(pid), ctx)) continue;
            double total = 0;
            Map<String, Double> contributions = new LinkedHashMap<>();
            for (String ch : CHANNELS) {
                if (!available.contains(ch)) continue;
                double w = effectiveWeights.getOrDefault(ch, 0.0);
                double ns = normalized.get(ch).getOrDefault(pid, 0.0);
                double c = w * ns;
                if (c > 0) contributions.put(ch, c);
                total += c;
            }
            scored.add(new Scored(pid, total, contributions, false));
        }
        return rerankAndReason(scored, ctx, params, stage, byId);
    }

    private static List<RecCandidate> fallback(RecContext ctx, Map<Long, ProductFeature> byId, String stage) {
        double maxHot = 0;
        for (ProductFeature p : byId.values()) maxHot = Math.max(maxHot, ctx.hotScores().getOrDefault(p.id(), 0.0));
        List<Scored> scored = new ArrayList<>();
        for (ProductFeature p : byId.values()) {
            if (!passesFilter(p.id(), p, ctx)) continue;
            double hs = ctx.hotScores().getOrDefault(p.id(), 0.0);
            double score = maxHot > 0 ? Math.max(0, hs) / maxHot : 0.0;
            scored.add(new Scored(p.id(), score, new LinkedHashMap<>(), false));
        }
        return rerankAndReason(scored, ctx, ctx.config().params(), stage, byId);
    }

    private static Map<Long, Double> buildSeeds(RecContext ctx, String stage) {
        Map<Long, Double> seeds = new LinkedHashMap<>();
        String scene = ctx.scene();
        if ("PRODUCT_SIMILAR".equals(scene)) {
            if (ctx.contextProductId() != null) seeds.put(ctx.contextProductId(), 1.0);
            return seeds;
        }
        if ("CART_RELATED".equals(scene)) {
            Map<Long, Integer> cart = ctx.cartSeedQuantities();
            if (cart != null && !cart.isEmpty()) {
                Map<Long, Double> history = ctx.seedProductWeights() == null ? Map.of() : ctx.seedProductWeights();
                for (Map.Entry<Long, Integer> e : cart.entrySet()) {
                    double base = Math.max(1.0, history.getOrDefault(e.getKey(), 0.0));
                    double factor = 1 + 0.2 * Math.log(1 + Math.max(0, e.getValue()));
                    seeds.put(e.getKey(), base * factor);
                }
                return seeds;
            }
        }
        if (ctx.seedProductWeights() != null) {
            for (Map.Entry<Long, Double> e : ctx.seedProductWeights().entrySet()) {
                if (e.getValue() > 0) seeds.put(e.getKey(), e.getValue());
            }
        }
        return seeds;
    }

    private static Map<Long, Double> topK(Map<Long, Double> scores, int limit) {
        if (scores == null || scores.isEmpty()) return new HashMap<>();
        List<Map.Entry<Long, Double>> list = new ArrayList<>(scores.entrySet());
        list.sort((a, b) -> {
            int c = Double.compare(b.getValue(), a.getValue());
            return c != 0 ? c : Long.compare(a.getKey(), b.getKey());
        });
        Map<Long, Double> result = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(limit, list.size()); i++) result.put(list.get(i).getKey(), list.get(i).getValue());
        return result;
    }

    private static double positiveMax(Map<Long, Double> map) {
        if (map == null) return 0;
        double max = 0;
        for (double v : map.values()) if (v > max) max = v;
        return max;
    }

    private record PrefResult(boolean available, Map<Long, Double> scores) {}

    private static PrefResult preferenceScores(RecContext ctx, Collection<ProductFeature> products) {
        UserProfileData profile = ctx.profile();
        ExplicitPref explicit = ctx.explicitPref();
        Map<Long, Double> catW = profile == null || profile.categoryWeights() == null ? Map.of() : profile.categoryWeights();
        Map<String, Double> tagW = profile == null || profile.tagWeights() == null ? Map.of() : profile.tagWeights();
        double maxCat = 0;
        for (double v : catW.values()) maxCat = Math.max(maxCat, v);
        boolean hasProfileCat = maxCat > 0;
        boolean hasExplicit = explicit != null;
        boolean catAvail = hasProfileCat || hasExplicit;

        boolean hasProfileTag = !tagW.isEmpty();
        boolean hasExplicitTag = explicit != null && explicit.tags() != null && !explicit.tags().isEmpty();
        boolean tagAvail = hasProfileTag || hasExplicitTag;

        boolean hasExplicitBudget = explicit != null && (explicit.minPrice() != null || explicit.maxPrice() != null);
        boolean hasBand = profile != null && profile.priceLow() != null && profile.priceHigh() != null;
        boolean priceAvail = hasExplicitBudget || hasBand;

        Map<Long, Double> scores = new HashMap<>();
        if (!catAvail && !tagAvail && !priceAvail) return new PrefResult(false, scores);
        for (ProductFeature p : products) {
            double num = 0, den = 0;
            if (catAvail) {
                double profileNorm = hasProfileCat ? catW.getOrDefault(p.categoryId(), 0.0) / maxCat : 0.0;
                double explicitCat = hasExplicit && explicit.categoryIds() != null && explicit.categoryIds().contains(p.categoryId()) ? 1.0 : 0.0;
                num += 0.60 * Math.max(profileNorm, explicitCat);
                den += 0.60;
            }
            if (tagAvail) {
                double profileTag = 0;
                if (hasProfileTag && p.tags() != null) {
                    for (String t : p.tags()) profileTag += tagW.getOrDefault(t, 0.0);
                    profileTag = Math.min(1.0, profileTag);
                }
                double explicitTag = 0;
                if (hasExplicitTag && p.tags() != null) {
                    int hit = 0;
                    for (String t : p.tags()) {
                        if (explicit.tags().contains(t)) hit++;
                    }
                    explicitTag = (double) hit / explicit.tags().size();
                }
                num += 0.25 * Math.max(profileTag, explicitTag);
                den += 0.25;
            }
            if (priceAvail) {
                double priceScore;
                if (hasExplicitBudget) {
                    boolean ok = true;
                    if (explicit.minPrice() != null && p.price() < explicit.minPrice()) ok = false;
                    if (explicit.maxPrice() != null && p.price() > explicit.maxPrice()) ok = false;
                    priceScore = ok ? 1.0 : 0.0;
                } else {
                    priceScore = p.price() >= profile.priceLow() && p.price() <= profile.priceHigh() ? 1.0 : 0.0;
                }
                num += 0.15 * priceScore;
                den += 0.15;
            }
            scores.put(p.id(), den > 0 ? num / den : 0.0);
        }
        return new PrefResult(true, scores);
    }

    private static boolean passesFilter(long pid, ProductFeature p, RecContext ctx) {
        if (ctx.dislikedProductIds() != null && ctx.dislikedProductIds().contains(pid)) return false;
        if (ctx.excludePurchased() && ctx.purchasedProductIds() != null && ctx.purchasedProductIds().contains(pid)) return false;
        if ("PRODUCT_SIMILAR".equals(ctx.scene()) && ctx.contextProductId() != null && ctx.contextProductId() == pid) return false;
        if ("CART_RELATED".equals(ctx.scene()) && ctx.cartProductQuantities() != null && ctx.cartProductQuantities().containsKey(pid)) return false;
        if ("AI_CHAT".equals(ctx.scene()) && ctx.hardFilter() != null) {
            HardFilter hf = ctx.hardFilter();
            if (hf.categoryId() != null && p.categoryId() != hf.categoryId() && p.parentCategoryId() != hf.categoryId()) return false;
            if (hf.minPrice() != null && p.price() < hf.minPrice()) return false;
            if (hf.maxPrice() != null && p.price() > hf.maxPrice()) return false;
            if (hf.tags() != null && !hf.tags().isEmpty()) {
                boolean hit = false;
                if (p.tags() != null) {
                    for (String t : p.tags()) {
                        for (String want : hf.tags()) {
                            if (t.equalsIgnoreCase(want)) { hit = true; break; }
                        }
                    }
                }
                if (!hit) return false;
            }
        }
        return true;
    }

    private static final class Scored {
        final long id;
        final double score;
        final Map<String, Double> contributions;
        boolean explored;

        Scored(long id, double score, Map<String, Double> contributions, boolean explored) {
            this.id = id;
            this.score = score;
            this.contributions = contributions;
            this.explored = explored;
        }
    }

    private static List<RecCandidate> rerankAndReason(List<Scored> input, RecContext ctx, Params params, String stage,
                                                      Map<Long, ProductFeature> byId) {
        List<Scored> sorted = new ArrayList<>(input);
        sorted.sort((a, b) -> {
            int c = Double.compare(b.score, a.score);
            if (c != 0) return c;
            int h = Double.compare(ctx.hotScores().getOrDefault(b.id, 0.0), ctx.hotScores().getOrDefault(a.id, 0.0));
            if (h != 0) return h;
            return Long.compare(a.id, b.id);
        });
        int n = Math.min(ctx.size(), sorted.size());
        if (n <= 0) return List.of();

        List<Scored> regular = new ArrayList<>();
        if (!ctx.diversify()) {
            regular.addAll(sorted.subList(0, n));
        } else {
            double ratio = params.diversity().maxPerCategoryRatio();
            int cap = Math.max(1, (int) Math.ceil(n * ratio));
            int maxConsecutive = params.diversity().maxConsecutiveSameCategory();
            Set<Long> pickedIds = new HashSet<>();
            Map<Long, Integer> catCount = new HashMap<>();
            long lastCat = Long.MIN_VALUE;
            int consecutive = 0;
            for (Scored s : sorted) {
                if (regular.size() >= n) break;
                ProductFeature p = byId.get(s.id);
                if (catCount.getOrDefault(p.categoryId(), 0) >= cap) continue;
                int nextConsec = p.categoryId() == lastCat ? consecutive + 1 : 1;
                if (nextConsec > maxConsecutive) continue;
                regular.add(s);
                pickedIds.add(s.id);
                catCount.merge(p.categoryId(), 1, Integer::sum);
                lastCat = p.categoryId();
                consecutive = nextConsec;
            }
            if (regular.size() < n) {
                for (Scored s : sorted) {
                    if (regular.size() >= n) break;
                    if (pickedIds.add(s.id)) regular.add(s);
                }
            }
        }

        List<Scored> finalList = new ArrayList<>();
        boolean exploreEnabled = ("HOME_FEED".equals(ctx.scene()) || "CART_RELATED".equals(ctx.scene()))
                && regular.size() >= params.exploration().minPageSize();
        if (exploreEnabled) {
            int size = regular.size();
            int e = Math.max(1, (int) Math.floor(size * params.exploration().ratio()));
            int regularCount = Math.max(0, size - e);
            Set<Long> regularIds = new HashSet<>();
            for (Scored s : regular) regularIds.add(s.id);
            LocalDateTime threshold = ctx.now().minusDays(params.exploration().newProductDays());
            List<Scored> explorePool = new ArrayList<>();
            for (Scored s : sorted) {
                if (regularIds.contains(s.id)) continue;
                ProductFeature p = byId.get(s.id);
                if (p.createdAt() != null && !p.createdAt().isBefore(threshold) && p.salesCount() == 0) {
                    explorePool.add(new Scored(s.id, s.score, s.contributions, true));
                }
            }
            explorePool.sort((a, b) -> {
                int h = Double.compare(ctx.hotScores().getOrDefault(b.id, 0.0), ctx.hotScores().getOrDefault(a.id, 0.0));
                if (h != 0) return h;
                return Long.compare(b.id, a.id);
            });
            List<Scored> explores = new ArrayList<>(explorePool.subList(0, Math.min(e, explorePool.size())));
            finalList.addAll(regular.subList(0, Math.min(regularCount, regular.size())));
            finalList.addAll(explores);
            if (finalList.size() < size) {
                for (int i = regularCount; i < regular.size() && finalList.size() < size; i++) finalList.add(regular.get(i));
            }
        } else {
            finalList.addAll(regular);
        }

        List<RecCandidate> result = new ArrayList<>();
        for (Scored s : finalList) {
            ProductFeature p = byId.get(s.id);
            String reasonCode = reasonCode(s, ctx, stage, byId);
            List<String> sources = new ArrayList<>();
            for (String ch : CHANNELS) {
                if (s.contributions.getOrDefault(ch, 0.0) > 0) sources.add(ch);
            }
            if (sources.isEmpty()) sources.add("hot");
            double clamped = Math.max(0, Math.min(1, s.score));
            result.add(new RecCandidate(p, clamped, sources, s.contributions, reasonCode, reasonText(reasonCode), s.explored,
                    ctx.hotScores().getOrDefault(s.id, 0.0)));
        }
        return result;
    }

    private static String reasonCode(Scored s, RecContext ctx, String stage, Map<Long, ProductFeature> byId) {
        if (s.explored) return "NEW_EXPLORE";
        if ("AI_CHAT".equals(ctx.scene())) return "AI_FILTER";
        String top = null;
        double best = 0;
        for (String ch : CHANNELS) {
            double c = s.contributions.getOrDefault(ch, 0.0);
            if (c > best) {
                best = c;
                top = ch;
            }
        }
        if (top == null) top = "hot";
        return switch (top) {
            case "itemcf" -> "CART_RELATED".equals(ctx.scene()) ? "CART_COOCCUR" : "SIMILAR_BEHAVIOR";
            case "content" -> "CONTENT_SIMILAR";
            case "preference" -> "COLD".equals(stage) ? "COLD_START_PREF" : "PREFERENCE_CATEGORY";
            case "hot" -> isPreferredCategory(byId.get(s.id), ctx) ? "HOT_CATEGORY" : "HOT_GLOBAL";
            default -> "HOT_GLOBAL";
        };
    }

    private static boolean isPreferredCategory(ProductFeature p, RecContext ctx) {
        if (p == null) return false;
        if (ctx.explicitPref() != null && ctx.explicitPref().categoryIds() != null && ctx.explicitPref().categoryIds().contains(p.categoryId())) return true;
        if (ctx.profile() == null || ctx.profile().categoryWeights() == null || ctx.profile().categoryWeights().isEmpty()) return false;
        List<Map.Entry<Long, Double>> entries = new ArrayList<>(ctx.profile().categoryWeights().entrySet());
        entries.sort((a, b) -> {
            int c = Double.compare(b.getValue(), a.getValue());
            return c != 0 ? c : Long.compare(a.getKey(), b.getKey());
        });
        for (int i = 0; i < Math.min(2, entries.size()); i++) {
            if (entries.get(i).getKey().equals(p.categoryId()) && entries.get(i).getValue() > 0) return true;
        }
        return false;
    }
}
