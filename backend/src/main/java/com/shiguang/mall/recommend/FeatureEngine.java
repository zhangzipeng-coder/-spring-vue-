package com.shiguang.mall.recommend;

import com.shiguang.mall.recommend.RecModels.*;

import java.util.*;

/**
 * 纯函数推荐特征与相似度计算：文本 bigram TF-IDF、内容相似度、ItemCF。
 */
public final class FeatureEngine {
    private FeatureEngine() {}

    public static Map<String, Integer> bigrams(String text) {
        Map<String, Integer> counts = new HashMap<>();
        if (text == null || text.isEmpty()) return counts;
        StringBuilder seq = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isLetterOrDigit(cp)) {
                seq.appendCodePoint(Character.toLowerCase(cp));
            } else {
                flushBigrams(seq, counts);
                seq.setLength(0);
            }
        }
        flushBigrams(seq, counts);
        return counts;
    }

    private static void flushBigrams(StringBuilder seq, Map<String, Integer> counts) {
        int len = seq.length();
        if (len == 0) return;
        if (len == 1) {
            counts.merge(seq.toString(), 1, Integer::sum);
            return;
        }
        for (int i = 0; i + 1 < len; i++) {
            counts.merge(seq.substring(i, i + 2), 1, Integer::sum);
        }
    }

    public static String productText(ProductFeature p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.name() == null ? "" : p.name()).append(' ');
        if (p.subtitle() != null) sb.append(p.subtitle()).append(' ');
        if (p.tags() != null) sb.append(String.join(" ", p.tags()));
        return sb.toString();
    }

    public static Map<Long, Map<String, Double>> buildTextVectors(List<ProductFeature> products) {
        int n = products.size();
        Map<Long, Map<String, Integer>> rawCounts = new HashMap<>();
        Map<String, Integer> df = new HashMap<>();
        for (ProductFeature p : products) {
            Map<String, Integer> bg = bigrams(productText(p));
            rawCounts.put(p.id(), bg);
            for (String term : bg.keySet()) df.merge(term, 1, Integer::sum);
        }
        Map<Long, Map<String, Double>> vectors = new HashMap<>();
        for (ProductFeature p : products) {
            Map<String, Integer> bg = rawCounts.get(p.id());
            int total = bg.values().stream().mapToInt(Integer::intValue).sum();
            Map<String, Double> vec = new HashMap<>();
            double norm = 0;
            if (total > 0) {
                for (Map.Entry<String, Integer> e : bg.entrySet()) {
                    double tf = (double) e.getValue() / total;
                    double idf = Math.log((double) (1 + n) / (1 + df.getOrDefault(e.getKey(), 0))) + 1.0;
                    double w = tf * idf;
                    vec.put(e.getKey(), w);
                    norm += w * w;
                }
                norm = Math.sqrt(norm);
                if (norm > 0) {
                    for (Map.Entry<String, Double> e : vec.entrySet()) e.setValue(e.getValue() / norm);
                }
            }
            vectors.put(p.id(), vec);
        }
        return vectors;
    }

    public static double cosine(Map<String, Double> a, Map<String, Double> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) return 0;
        Map<String, Double> small = a.size() <= b.size() ? a : b;
        Map<String, Double> large = small == a ? b : a;
        double dot = 0;
        for (Map.Entry<String, Double> e : small.entrySet()) {
            Double v = large.get(e.getKey());
            if (v != null) dot += e.getValue() * v;
        }
        return dot;
    }

    public static double contentScore(ProductFeature a, ProductFeature b, double textCosine) {
        double catSim = a.categoryId() == b.categoryId() ? 1.0 : (a.parentCategoryId() == b.parentCategoryId() ? 0.5 : 0.0);
        double brandSim = (a.brand() != null && !a.brand().isBlank() && b.brand() != null && !b.brand().isBlank()
                && a.brand().trim().equalsIgnoreCase(b.brand().trim())) ? 1.0 : 0.0;
        Set<String> ta = a.tags() == null ? Set.of() : new HashSet<>(a.tags());
        Set<String> tb = b.tags() == null ? Set.of() : new HashSet<>(b.tags());
        Set<String> union = new HashSet<>(ta);
        union.addAll(tb);
        double jaccard = 0;
        if (!union.isEmpty()) {
            Set<String> inter = new HashSet<>(ta);
            inter.retainAll(tb);
            jaccard = (double) inter.size() / union.size();
        }
        double priceCloseness = 0;
        if (a.price() > 0 && b.price() > 0) {
            double mx = Math.max(a.price(), b.price());
            priceCloseness = 1.0 - Math.abs(a.price() - b.price()) / mx;
            priceCloseness = Math.max(0, Math.min(1, priceCloseness));
        }
        return 0.30 * catSim + 0.15 * brandSim + 0.25 * jaccard + 0.10 * priceCloseness + 0.20 * textCosine;
    }

    /**
     * 构造 ItemCF 相似邻居：sim(i,j)=dot/(norm_i*norm_j+λ)，仅保留共同用户数≥minCooccur 的物品对，每个商品取前 topK。
     */
    public static Map<Long, Map<Long, Double>> buildItemCf(List<UserItemWeight> userItems, Set<Long> candidateIds, Similarity cfg) {
        Map<Long, Map<Long, Double>> itemUsers = new HashMap<>();
        for (UserItemWeight w : userItems) {
            if (!candidateIds.contains(w.productId()) || w.weight() <= 0) continue;
            itemUsers.computeIfAbsent(w.productId(), k -> new HashMap<>()).merge(w.userId(), w.weight(), Double::sum);
        }
        Map<Long, Double> norms = new HashMap<>();
        for (Map.Entry<Long, Map<Long, Double>> e : itemUsers.entrySet()) {
            double sum = 0;
            for (double w : e.getValue().values()) sum += w * w;
            norms.put(e.getKey(), Math.sqrt(sum));
        }
        List<Long> ids = new ArrayList<>(itemUsers.keySet());
        Collections.sort(ids);
        Map<Long, List<Map.Entry<Long, Double>>> neighbors = new HashMap<>();
        for (int i = 0; i < ids.size(); i++) {
            long a = ids.get(i);
            Map<Long, Double> ua = itemUsers.get(a);
            for (int j = i + 1; j < ids.size(); j++) {
                long b = ids.get(j);
                Map<Long, Double> ub = itemUsers.get(b);
                Map<Long, Double> small = ua.size() <= ub.size() ? ua : ub;
                Map<Long, Double> large = small == ua ? ub : ua;
                int common = 0;
                double dot = 0;
                for (Map.Entry<Long, Double> e : small.entrySet()) {
                    Double wb = large.get(e.getKey());
                    if (wb != null) {
                        common++;
                        dot += e.getValue() * wb;
                    }
                }
                if (common < cfg.minCooccur()) continue;
                double denom = norms.get(a) * norms.get(b) + cfg.shrinkage();
                if (denom <= 0) continue;
                double sim = dot / denom;
                if (sim <= 1e-12) continue;
                neighbors.computeIfAbsent(a, k -> new ArrayList<>()).add(Map.entry(b, sim));
                neighbors.computeIfAbsent(b, k -> new ArrayList<>()).add(Map.entry(a, sim));
            }
        }
        Map<Long, Map<Long, Double>> result = new HashMap<>();
        for (Map.Entry<Long, List<Map.Entry<Long, Double>>> e : neighbors.entrySet()) {
            List<Map.Entry<Long, Double>> list = e.getValue();
            list.sort((x, y) -> {
                int c = Double.compare(y.getValue(), x.getValue());
                return c != 0 ? c : Long.compare(x.getKey(), y.getKey());
            });
            Map<Long, Double> map = new LinkedHashMap<>();
            for (int i = 0; i < Math.min(cfg.topK(), list.size()); i++) map.put(list.get(i).getKey(), list.get(i).getValue());
            result.put(e.getKey(), map);
        }
        return result;
    }

    /** 计算内容相似邻居（每个商品取 topK）。 */
    public static Map<Long, Map<Long, Double>> buildContentNeighbors(List<ProductFeature> products, Similarity cfg) {
        Map<Long, Map<String, Double>> vectors = buildTextVectors(products);
        int n = products.size();
        List<List<Map.Entry<Long, Double>>> lists = new ArrayList<>(n);
        for (int i = 0; i < n; i++) lists.add(new ArrayList<>());
        for (int i = 0; i < n; i++) {
            ProductFeature a = products.get(i);
            for (int j = i + 1; j < n; j++) {
                ProductFeature b = products.get(j);
                double cos = cosine(vectors.get(a.id()), vectors.get(b.id()));
                double sim = contentScore(a, b, cos);
                if (sim > 1e-12) {
                    lists.get(i).add(Map.entry(b.id(), sim));
                    lists.get(j).add(Map.entry(a.id(), sim));
                }
            }
        }
        Map<Long, Map<Long, Double>> result = new HashMap<>();
        for (int i = 0; i < n; i++) {
            List<Map.Entry<Long, Double>> list = lists.get(i);
            list.sort((x, y) -> {
                int c = Double.compare(y.getValue(), x.getValue());
                return c != 0 ? c : Long.compare(x.getKey(), y.getKey());
            });
            Map<Long, Double> map = new LinkedHashMap<>();
            for (int k = 0; k < Math.min(cfg.topK(), list.size()); k++) map.put(list.get(k).getKey(), list.get(k).getValue());
            result.put(products.get(i).id(), map);
        }
        return result;
    }
}
