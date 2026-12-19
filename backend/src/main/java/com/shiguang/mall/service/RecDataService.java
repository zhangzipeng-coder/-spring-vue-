package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import com.shiguang.mall.recommend.RecModels.*;
import com.shiguang.mall.recommend.RecSignals;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class RecDataService {
    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final UserBehaviorMapper behaviorMapper;
    private final RecItemSimilarityMapper similarityMapper;
    private final RecItemStatMapper statMapper;
    private final RecUserProfileMapper profileMapper;
    private final UserPreferenceMapper preferenceMapper;
    private final CartItemMapper cartItemMapper;

    public RecDataService(ProductMapper productMapper, ProductCategoryMapper categoryMapper, UserBehaviorMapper behaviorMapper,
                          RecItemSimilarityMapper similarityMapper, RecItemStatMapper statMapper, RecUserProfileMapper profileMapper,
                          UserPreferenceMapper preferenceMapper, CartItemMapper cartItemMapper) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.behaviorMapper = behaviorMapper;
        this.similarityMapper = similarityMapper;
        this.statMapper = statMapper;
        this.profileMapper = profileMapper;
        this.preferenceMapper = preferenceMapper;
        this.cartItemMapper = cartItemMapper;
    }

    public Map<Long, Entities.ProductCategory> allCategories() {
        Map<Long, Entities.ProductCategory> map = new HashMap<>();
        for (Entities.ProductCategory c : categoryMapper.selectList(null)) map.put(c.getId(), c);
        return map;
    }

    private ProductFeature toFeature(Entities.Product p, Map<Long, Entities.ProductCategory> cats) {
        Entities.ProductCategory c = cats.get(p.getCategoryId());
        long parentId = c == null ? 0 : c.getParentId();
        return new ProductFeature(p.getId(), p.getCategoryId(), parentId, c == null ? "" : c.getName(), p.getBrand(),
                JsonUtils.parseList(p.getTags(), String.class), p.getPrice() == null ? 0 : p.getPrice().doubleValue(),
                p.getName(), p.getSubtitle(), p.getCreatedAt(), p.getSalesCount() == null ? 0 : p.getSalesCount(),
                p.getStock() == null ? 0 : p.getStock(), p.getMainImage(), p.getOriginalPrice(),
                p.getRatingAvg() == null ? java.math.BigDecimal.ZERO : p.getRatingAvg(), p.getReviewCount() == null ? 0 : p.getReviewCount());
    }

    public List<ProductFeature> loadSellableFeatures() {
        Map<Long, Entities.ProductCategory> cats = allCategories();
        List<Entities.Product> products = productMapper.selectList(Wrappers.<Entities.Product>lambdaQuery()
                .isNull(Entities.Product::getDeletedAt).eq(Entities.Product::getStatus, "ON_SALE")
                .gt(Entities.Product::getStock, 0).orderByAsc(Entities.Product::getId));
        List<ProductFeature> result = new ArrayList<>();
        for (Entities.Product p : products) {
            Entities.ProductCategory c = cats.get(p.getCategoryId());
            if (c == null || c.getDeletedAt() != null || !"ENABLED".equals(c.getStatus())) continue;
            Entities.ProductCategory pc = cats.get(c.getParentId());
            if (pc == null || pc.getDeletedAt() != null || !"ENABLED".equals(pc.getStatus())) continue;
            result.add(toFeature(p, cats));
        }
        return result;
    }

    /** 评测候选集：ON_SALE 且未删除（不要求库存与分类启用）。 */
    public List<ProductFeature> loadOnSaleFeatures() {
        Map<Long, Entities.ProductCategory> cats = allCategories();
        List<Entities.Product> products = productMapper.selectList(Wrappers.<Entities.Product>lambdaQuery()
                .isNull(Entities.Product::getDeletedAt).eq(Entities.Product::getStatus, "ON_SALE").orderByAsc(Entities.Product::getId));
        List<ProductFeature> result = new ArrayList<>();
        for (Entities.Product p : products) result.add(toFeature(p, cats));
        return result;
    }

    public Map<Long, ProductFeature> allProductFeatures() {
        Map<Long, Entities.ProductCategory> cats = allCategories();
        Map<Long, ProductFeature> map = new HashMap<>();
        for (Entities.Product p : productMapper.selectList(null)) map.put(p.getId(), toFeature(p, cats));
        return map;
    }

    public Map<Long, Map<Long, SimScores>> loadSimilarities() {
        Map<Long, Map<Long, SimScores>> map = new HashMap<>();
        for (Entities.RecItemSimilarity s : similarityMapper.selectList(null)) {
            map.computeIfAbsent(s.getItemId(), k -> new HashMap<>())
                    .put(s.getSimilarItemId(), new SimScores(s.getItemcfScore() == null ? 0 : s.getItemcfScore().doubleValue(),
                            s.getContentScore() == null ? 0 : s.getContentScore().doubleValue()));
        }
        return map;
    }

    public Map<Long, Double> loadHotScores() {
        Map<Long, Double> map = new HashMap<>();
        for (Entities.RecItemStat st : statMapper.selectList(null)) {
            map.put(st.getProductId(), st.getHotScore() == null ? 0 : st.getHotScore().doubleValue());
        }
        return map;
    }

    public List<Entities.UserBehavior> loadUserBehaviors(Long userId, Collection<String> types, LocalDateTime from, Integer limit) {
        var qw = Wrappers.<Entities.UserBehavior>lambdaQuery()
                .eq(Entities.UserBehavior::getUserId, userId)
                .in(Entities.UserBehavior::getBehaviorType, types)
                .ge(Entities.UserBehavior::getOccurredAt, from)
                .orderByDesc(Entities.UserBehavior::getOccurredAt).orderByDesc(Entities.UserBehavior::getId);
        if (limit != null) qw.last("LIMIT " + limit);
        return behaviorMapper.selectList(qw);
    }

    public List<Entities.UserBehavior> loadAllBehaviors(Collection<String> types, LocalDateTime from, LocalDateTime untilExclusive) {
        return behaviorMapper.selectList(Wrappers.<Entities.UserBehavior>lambdaQuery()
                .in(Entities.UserBehavior::getBehaviorType, types)
                .ge(Entities.UserBehavior::getOccurredAt, from)
                .lt(untilExclusive != null, Entities.UserBehavior::getOccurredAt, untilExclusive)
                .isNotNull(Entities.UserBehavior::getProductId)
                .orderByAsc(Entities.UserBehavior::getOccurredAt).orderByAsc(Entities.UserBehavior::getId));
    }

    public ExplicitPref loadExplicitPref(Long userId) {
        Entities.UserPreference pref = preferenceMapper.selectById(userId);
        if (pref == null) return null;
        List<Long> ids = JsonUtils.parse(pref.getCategoryIds(), new TypeReference<List<Long>>() {});
        List<String> tags = JsonUtils.parse(pref.getTags(), new TypeReference<List<String>>() {});
        return new ExplicitPref(ids == null ? Set.of() : new LinkedHashSet<>(ids),
                pref.getMinPrice() == null ? null : pref.getMinPrice().doubleValue(),
                pref.getMaxPrice() == null ? null : pref.getMaxPrice().doubleValue(),
                tags == null ? Set.of() : new LinkedHashSet<>(tags));
    }

    public UserProfileData loadProfile(Long userId) {
        Entities.RecUserProfile profile = profileMapper.selectById(userId);
        if (profile == null) return null;
        Map<String, Double> rawCat = JsonUtils.parse(profile.getCategoryWeights(), new TypeReference<Map<String, Double>>() {});
        Map<Long, Double> cat = new LinkedHashMap<>();
        if (rawCat != null) rawCat.forEach((k, v) -> {
            try { cat.put(Long.parseLong(k), v); } catch (Exception ignored) {}
        });
        Map<String, Double> tags = JsonUtils.parse(profile.getTagWeights(), new TypeReference<Map<String, Double>>() {});
        Double low = null, high = null;
        Map<String, Object> band = JsonUtils.parse(profile.getPriceBand(), new TypeReference<Map<String, Object>>() {});
        if (band != null) {
            if (band.get("low") instanceof Number n) low = n.doubleValue();
            if (band.get("high") instanceof Number n) high = n.doubleValue();
        }
        return new UserProfileData(cat, tags == null ? Map.of() : tags, low, high,
                profile.getEffectiveBehaviorCount() == null ? 0 : profile.getEffectiveBehaviorCount(),
                profile.getProfileStage());
    }

    public Map<Long, Integer> loadCartQuantities(Long userId) {
        Map<Long, Integer> map = new LinkedHashMap<>();
        for (Entities.CartItem ci : cartItemMapper.selectList(Wrappers.<Entities.CartItem>lambdaQuery().eq(Entities.CartItem::getUserId, userId))) {
            map.put(ci.getProductId(), ci.getQuantity());
        }
        return map;
    }

    public Set<Long> loadBehaviorProductSet(Long userId, String type, LocalDateTime from) {
        Set<Long> set = new HashSet<>();
        for (Entities.UserBehavior b : loadUserBehaviors(userId, List.of(type), from, null)) {
            if (b.getProductId() != null) set.add(b.getProductId());
        }
        return set;
    }

    public List<RecSignals.EffectiveEvent> onlineHistoryEvents(Long userId, RecConfigPayload config, LocalDateTime now) {
        List<Entities.UserBehavior> rows = loadUserBehaviors(userId, RecSignals.POSITIVE, now.minusDays(90), 100);
        return RecSignals.effectiveEvents(rows, now.minusDays(90), now, config.behaviorWeights(), config.params().halfLifeDays());
    }
}
