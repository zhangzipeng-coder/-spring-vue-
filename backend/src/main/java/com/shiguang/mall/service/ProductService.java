package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ProductService {
    private static final Set<String> SORTS = Set.of("default", "sales", "price_asc", "price_desc", "newest", "rating");

    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final ReviewMapper reviewMapper;
    private final UserMapper userMapper;
    private final CartItemMapper cartItemMapper;
    private final FavoriteMapper favoriteMapper;
    private final OrderItemMapper orderItemMapper;
    private final CategoryService categoryService;

    public ProductService(ProductMapper productMapper, ProductCategoryMapper categoryMapper, ReviewMapper reviewMapper,
                          UserMapper userMapper, CartItemMapper cartItemMapper, FavoriteMapper favoriteMapper,
                          OrderItemMapper orderItemMapper, CategoryService categoryService) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.reviewMapper = reviewMapper;
        this.userMapper = userMapper;
        this.cartItemMapper = cartItemMapper;
        this.favoriteMapper = favoriteMapper;
        this.orderItemMapper = orderItemMapper;
        this.categoryService = categoryService;
    }

    public PageResult<Map<String, Object>> publicSearch(String q, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice,
                                                        String sort, Integer page, Integer size) {
        String keyword = q == null ? null : q.trim();
        if (keyword != null && keyword.length() > 50) throw BizException.validation("搜索关键词不能超过 50 字");
        if (keyword != null && keyword.isEmpty()) keyword = null;
        String sortKey = sort == null || sort.isBlank() ? "default" : sort;
        if (!SORTS.contains(sortKey)) throw BizException.validation("排序方式不合法");
        if (minPrice != null && minPrice.signum() < 0 || maxPrice != null && maxPrice.signum() < 0) throw BizException.validation("价格区间不能小于 0");
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) throw BizException.validation("最低价格不能高于最高价格");
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        List<Long> categoryIds = categoryService.resolveCategoryIds(categoryId);
        boolean ft = keyword != null && keyword.length() >= 2;
        Page<Map<String, Object>> mp = new Page<>(p, s);
        IPage<Map<String, Object>> result = productMapper.searchPublic(mp, keyword, ft, categoryIds, minPrice, maxPrice, sortKey);
        if (ft && result.getTotal() == 0) {
            Page<Map<String, Object>> fallback = new Page<>(p, s);
            result = productMapper.searchPublic(fallback, keyword, false, categoryIds, minPrice, maxPrice, sortKey);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> row : result.getRecords()) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            Object stock = row.get("stock");
            item.put("available", stock instanceof Number n && n.intValue() > 0);
            list.add(item);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public Map<String, Object> publicDetail(Long id, Long optionalUserId) {
        Entities.Product product = requirePublicProduct(id);
        Entities.ProductCategory cat = categoryMapper.selectById(product.getCategoryId());
        Entities.ProductCategory parent = cat == null ? null : categoryMapper.selectById(cat.getParentId());
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", product.getId());
        map.put("name", product.getName());
        map.put("subtitle", product.getSubtitle());
        map.put("brand", product.getBrand());
        map.put("categoryId", product.getCategoryId());
        map.put("categoryName", cat == null ? null : cat.getName());
        map.put("parentCategoryId", parent == null ? null : parent.getId());
        map.put("parentCategoryName", parent == null ? null : parent.getName());
        map.put("price", product.getPrice());
        map.put("originalPrice", product.getOriginalPrice());
        map.put("stock", product.getStock());
        map.put("available", product.getStock() != null && product.getStock() > 0);
        map.put("unit", product.getUnit());
        map.put("mainImage", product.getMainImage());
        map.put("images", JsonUtils.parseList(product.getImages(), String.class));
        map.put("description", product.getDescription());
        map.put("tags", JsonUtils.parseList(product.getTags(), String.class));
        map.put("attributes", parseAttributes(product.getAttributes()));
        map.put("salesCount", product.getSalesCount());
        map.put("favoriteCount", product.getFavoriteCount());
        map.put("reviewCount", product.getReviewCount());
        map.put("ratingAvg", product.getRatingAvg());
        boolean fav = false;
        if (optionalUserId != null) {
            Long c = favoriteMapper.selectCount(Wrappers.<Entities.Favorite>lambdaQuery()
                    .eq(Entities.Favorite::getUserId, optionalUserId).eq(Entities.Favorite::getProductId, id));
            fav = c != null && c > 0;
        }
        map.put("isFavorite", fav);
        map.put("status", product.getStatus());
        return map;
    }

    public PageResult<Map<String, Object>> publicReviews(Long productId, Integer page, Integer size) {
        Entities.Product product = productMapper.selectById(productId);
        if (product == null || product.getDeletedAt() != null || !"ON_SALE".equals(product.getStatus())) throw BizException.notFound("商品不存在");
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.Review> mp = new Page<>(p, s);
        IPage<Entities.Review> result = reviewMapper.selectPage(mp, Wrappers.<Entities.Review>lambdaQuery()
                .eq(Entities.Review::getProductId, productId)
                .eq(Entities.Review::getStatus, "VISIBLE")
                .orderByDesc(Entities.Review::getCreatedAt)
                .orderByDesc(Entities.Review::getId));
        Map<Long, Entities.User> users = new HashMap<>();
        for (Entities.Review r : result.getRecords()) {
            if (!Integer.valueOf(1).equals(r.getAnonymous()) && !users.containsKey(r.getUserId())) {
                Entities.User u = userMapper.selectById(r.getUserId());
                if (u != null) users.put(u.getId(), u);
            }
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.Review r : result.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            boolean anonymous = Integer.valueOf(1).equals(r.getAnonymous());
            Entities.User u = users.get(r.getUserId());
            m.put("id", r.getId());
            m.put("rating", r.getRating());
            m.put("content", r.getContent());
            m.put("images", JsonUtils.parseList(r.getImages(), String.class));
            m.put("anonymous", anonymous);
            m.put("nickname", anonymous ? "匿名用户" : (u == null ? "用户" : u.getNickname()));
            m.put("avatarUrl", anonymous || u == null ? null : u.getAvatarUrl());
            m.put("createdAt", r.getCreatedAt());
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public PageResult<Map<String, Object>> adminList(String keyword, Long categoryId, String status, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        var qw = Wrappers.<Entities.Product>lambdaQuery()
                .isNull(Entities.Product::getDeletedAt)
                .like(keyword != null && !keyword.isBlank(), Entities.Product::getName, keyword == null ? null : keyword.trim())
                .eq(status != null && !status.isBlank(), Entities.Product::getStatus, status)
                .orderByDesc(Entities.Product::getUpdatedAt)
                .orderByDesc(Entities.Product::getId);
        if (categoryId != null) {
            List<Long> ids = categoryService.resolveCategoryIds(categoryId);
            qw.in(Entities.Product::getCategoryId, ids);
        }
        Page<Entities.Product> mp = new Page<>(p, s);
        IPage<Entities.Product> result = productMapper.selectPage(mp, qw);
        Map<Long, String> catNames = categoryNames();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.Product pr : result.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", pr.getId());
            m.put("name", pr.getName());
            m.put("mainImage", pr.getMainImage());
            m.put("categoryId", pr.getCategoryId());
            m.put("categoryName", catNames.get(pr.getCategoryId()));
            m.put("price", pr.getPrice());
            m.put("stock", pr.getStock());
            m.put("status", pr.getStatus());
            m.put("salesCount", pr.getSalesCount());
            m.put("ratingAvg", pr.getRatingAvg());
            m.put("reviewCount", pr.getReviewCount());
            m.put("version", pr.getVersion());
            m.put("updatedAt", pr.getUpdatedAt());
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public Map<String, Object> adminDetail(Long id) {
        Entities.Product p = requireProduct(id);
        Entities.ProductCategory cat = categoryMapper.selectById(p.getCategoryId());
        Map<String, Object> m = adminFullView(p, cat);
        return m;
    }

    @Transactional
    public Map<String, Object> create(Dtos.ProductSaveReq req) {
        Validated v = validate(req);
        Entities.Product p = new Entities.Product();
        applyFields(p, req, v);
        LocalDateTime now = LocalDateTime.now();
        p.setStatus("DRAFT");
        p.setSalesCount(0);
        p.setFavoriteCount(0);
        p.setReviewCount(0);
        p.setRatingAvg(BigDecimal.ZERO.setScale(2));
        p.setVersion(0);
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        productMapper.insert(p);
        return adminDetail(p.getId());
    }

    @Transactional
    public Map<String, Object> update(Long id, Dtos.ProductSaveReq req) {
        Entities.Product p = requireProduct(id);
        if (req.version() == null) throw BizException.validation("version 不能为空");
        if (!Objects.equals(req.version(), p.getVersion())) {
            throw BizException.conflict("PRODUCT_VERSION_CONFLICT", "商品已被其他操作修改，请刷新后重试");
        }
        Validated v = validate(req);
        Entities.Product fields = new Entities.Product();
        applyFields(fields, req, v);
        int newVersion = (p.getVersion() == null ? 0 : p.getVersion()) + 1;
        int rows = productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                .eq(Entities.Product::getId, id).eq(Entities.Product::getVersion, req.version()).isNull(Entities.Product::getDeletedAt)
                .set(Entities.Product::getCategoryId, fields.getCategoryId())
                .set(Entities.Product::getName, fields.getName())
                .set(Entities.Product::getSubtitle, fields.getSubtitle())
                .set(Entities.Product::getBrand, fields.getBrand())
                .set(Entities.Product::getPrice, fields.getPrice())
                .set(Entities.Product::getOriginalPrice, fields.getOriginalPrice())
                .set(Entities.Product::getStock, fields.getStock())
                .set(Entities.Product::getUnit, fields.getUnit())
                .set(Entities.Product::getMainImage, fields.getMainImage())
                .set(Entities.Product::getImages, fields.getImages())
                .set(Entities.Product::getDescription, fields.getDescription())
                .set(Entities.Product::getTags, fields.getTags())
                .set(Entities.Product::getAttributes, fields.getAttributes())
                .set(Entities.Product::getSearchText, fields.getSearchText())
                .set(Entities.Product::getVersion, newVersion)
                .set(Entities.Product::getUpdatedAt, LocalDateTime.now()));
        if (rows == 0) throw BizException.conflict("PRODUCT_VERSION_CONFLICT", "商品已被其他操作修改，请刷新后重试");
        return adminDetail(id);
    }

    @Transactional
    public Map<String, Object> onSale(Long id, Dtos.ProductVersionReq req) {
        Entities.Product p = requireProduct(id);
        if (req != null && req.version() != null && !Objects.equals(req.version(), p.getVersion())) {
            throw BizException.conflict("PRODUCT_VERSION_CONFLICT", "商品已被其他操作修改，请刷新后重试");
        }
        Entities.ProductCategory cat = categoryMapper.selectById(p.getCategoryId());
        Entities.ProductCategory parent = cat == null ? null : categoryMapper.selectById(cat.getParentId());
        boolean complete = cat != null && cat.getDeletedAt() == null && Objects.equals(cat.getLevel(), 2) && "ENABLED".equals(cat.getStatus())
                && parent != null && parent.getDeletedAt() == null && "ENABLED".equals(parent.getStatus())
                && p.getPrice() != null && p.getPrice().signum() > 0
                && p.getStock() != null && p.getStock() > 0
                && p.getName() != null && p.getName().length() >= 2
                && p.getMainImage() != null && !p.getMainImage().isBlank();
        if (!complete) throw BizException.conflict("PRODUCT_NOT_AVAILABLE", "商品字段不完整、分类已禁用或库存不足，无法上架");
        if (!"ON_SALE".equals(p.getStatus())) {
            Entities.Product upd = new Entities.Product();
            upd.setId(id);
            upd.setStatus("ON_SALE");
            int ver = (p.getVersion() == null ? 0 : p.getVersion()) + 1;
            upd.setVersion(ver);
            upd.setUpdatedAt(LocalDateTime.now());
            int rows = productMapper.update(upd, Wrappers.<Entities.Product>lambdaUpdate()
                    .eq(Entities.Product::getId, id).eq(Entities.Product::getVersion, p.getVersion()).isNull(Entities.Product::getDeletedAt));
            if (rows == 0) throw BizException.conflict("PRODUCT_VERSION_CONFLICT", "商品已被其他操作修改，请刷新后重试");
        }
        return adminSummary(requireProduct(id));
    }

    @Transactional
    public Map<String, Object> offShelf(Long id) {
        Entities.Product p = requireProduct(id);
        if (!"OFF_SHELF".equals(p.getStatus())) {
            Entities.Product upd = new Entities.Product();
            upd.setId(id);
            upd.setStatus("OFF_SHELF");
            upd.setVersion((p.getVersion() == null ? 0 : p.getVersion()) + 1);
            upd.setUpdatedAt(LocalDateTime.now());
            productMapper.updateById(upd);
        }
        return adminSummary(requireProduct(id));
    }

    @Transactional
    public void delete(Long id) {
        Entities.Product p = requireProduct(id);
        Long ordered = orderItemMapper.selectCount(Wrappers.<Entities.OrderItem>lambdaQuery().eq(Entities.OrderItem::getProductId, id));
        if (ordered != null && ordered > 0) throw BizException.conflict("PRODUCT_HAS_ORDERS", "该商品已出现在订单中，只能下架不能删除");
        Entities.Product upd = new Entities.Product();
        upd.setId(id);
        upd.setStatus("OFF_SHELF");
        upd.setDeletedAt(LocalDateTime.now());
        upd.setUpdatedAt(LocalDateTime.now());
        upd.setVersion((p.getVersion() == null ? 0 : p.getVersion()) + 1);
        productMapper.updateById(upd);
        cartItemMapper.delete(Wrappers.<Entities.CartItem>lambdaQuery().eq(Entities.CartItem::getProductId, id));
        favoriteMapper.delete(Wrappers.<Entities.Favorite>lambdaQuery().eq(Entities.Favorite::getProductId, id));
    }

    private record Validated(Entities.ProductCategory category, List<String> images, String mainImage, List<String> tags,
                             List<Map<String, String>> attributes, String subtitle, String brand, String unit) {}

    private Validated validate(Dtos.ProductSaveReq req) {
        Entities.ProductCategory cat = categoryMapper.selectById(req.categoryId());
        if (cat == null || cat.getDeletedAt() != null || !Objects.equals(cat.getLevel(), 2)) {
            throw BizException.validation("商品必须归属未删除的二级分类");
        }
        if (!"ENABLED".equals(cat.getStatus())) throw BizException.validation("商品所属分类已禁用");
        if (req.images() == null || req.images().isEmpty() || req.images().size() > 6) throw BizException.validation("商品图集需为 1-6 张");
        List<String> images = new ArrayList<>();
        for (String img : req.images()) {
            if (img == null || img.isBlank()) throw BizException.validation("图片地址不能为空");
            images.add(img.trim());
        }
        if (req.mainImage() == null || req.mainImage().isBlank() || !images.contains(req.mainImage().trim())) {
            throw BizException.validation("主图必须在图集中");
        }
        if (req.originalPrice() != null && req.originalPrice().compareTo(req.price()) < 0) {
            throw BizException.validation("划线原价不能低于售价");
        }
        List<String> tags = new ArrayList<>();
        if (req.tags() != null) {
            if (req.tags().size() > 10) throw BizException.validation("标签最多 10 个");
            LinkedHashSet<String> set = new LinkedHashSet<>();
            for (String t : req.tags()) {
                if (t == null) throw BizException.validation("标签不合法");
                String tag = t.trim();
                if (tag.isEmpty() || tag.length() > 20) throw BizException.validation("每个标签长度需为 1-20 字");
                set.add(tag);
            }
            tags.addAll(set);
        }
        List<Map<String, String>> attrs = new ArrayList<>();
        if (req.attributes() != null) {
            if (req.attributes().size() > 20) throw BizException.validation("属性最多 20 项");
            for (Dtos.AttributeReq a : req.attributes()) {
                if (a == null || a.name() == null || a.name().isBlank() || a.value() == null || a.value().isBlank()) {
                    throw BizException.validation("商品属性名称和值不能为空");
                }
                Map<String, String> item = new LinkedHashMap<>();
                item.put("name", a.name().trim());
                item.put("value", a.value().trim());
                attrs.add(item);
            }
        }
        String subtitle = req.subtitle() == null || req.subtitle().isBlank() ? null : req.subtitle().trim();
        String brand = req.brand() == null || req.brand().isBlank() ? null : req.brand().trim();
        String unit = req.unit() == null || req.unit().isBlank() ? "件" : req.unit().trim();
        if (unit.length() > 10) throw BizException.validation("单位不能超过 10 字");
        return new Validated(cat, images, req.mainImage().trim(), tags, attrs, subtitle, brand, unit);
    }

    private void applyFields(Entities.Product p, Dtos.ProductSaveReq req, Validated v) {
        p.setCategoryId(req.categoryId());
        p.setName(req.name().trim());
        p.setSubtitle(v.subtitle());
        p.setBrand(v.brand());
        p.setPrice(req.price());
        p.setOriginalPrice(req.originalPrice());
        p.setStock(req.stock());
        p.setUnit(v.unit());
        p.setMainImage(v.mainImage());
        p.setImages(JsonUtils.toJson(v.images()));
        p.setDescription(req.description());
        p.setTags(JsonUtils.toJson(v.tags()));
        p.setAttributes(JsonUtils.toJson(v.attributes()));
        p.setSearchText(buildSearchText(p, v.category()));
    }

    private String buildSearchText(Entities.Product p, Entities.ProductCategory cat) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.getName() == null ? "" : p.getName()).append(' ');
        if (p.getSubtitle() != null) sb.append(p.getSubtitle()).append(' ');
        if (p.getBrand() != null) sb.append(p.getBrand()).append(' ');
        for (String t : JsonUtils.parseList(p.getTags(), String.class)) sb.append(t).append(' ');
        if (cat != null) sb.append(cat.getName());
        String text = sb.toString().trim();
        return text.length() > 1000 ? text.substring(0, 1000) : text;
    }

    private Entities.Product requireProduct(Long id) {
        Entities.Product p = productMapper.selectById(id);
        if (p == null || p.getDeletedAt() != null) throw BizException.notFound("商品不存在");
        return p;
    }

    private Entities.Product requirePublicProduct(Long id) {
        Entities.Product p = productMapper.selectById(id);
        if (p == null || p.getDeletedAt() != null || !"ON_SALE".equals(p.getStatus())) throw BizException.notFound("商品不存在或已下架");
        Entities.ProductCategory cat = categoryMapper.selectById(p.getCategoryId());
        if (cat == null || cat.getDeletedAt() != null || !"ENABLED".equals(cat.getStatus())) throw BizException.notFound("商品不存在或已下架");
        Entities.ProductCategory parent = categoryMapper.selectById(cat.getParentId());
        if (parent == null || parent.getDeletedAt() != null || !"ENABLED".equals(parent.getStatus())) throw BizException.notFound("商品不存在或已下架");
        return p;
    }

    private Map<Long, String> categoryNames() {
        Map<Long, String> map = new HashMap<>();
        for (Entities.ProductCategory c : categoryMapper.selectList(null)) map.put(c.getId(), c.getName());
        return map;
    }

    private Map<String, Object> adminSummary(Entities.Product pr) {
        Map<Long, String> catNames = categoryNames();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", pr.getId());
        m.put("name", pr.getName());
        m.put("mainImage", pr.getMainImage());
        m.put("categoryId", pr.getCategoryId());
        m.put("categoryName", catNames.get(pr.getCategoryId()));
        m.put("price", pr.getPrice());
        m.put("stock", pr.getStock());
        m.put("status", pr.getStatus());
        m.put("salesCount", pr.getSalesCount());
        m.put("ratingAvg", pr.getRatingAvg());
        m.put("reviewCount", pr.getReviewCount());
        m.put("version", pr.getVersion());
        m.put("updatedAt", pr.getUpdatedAt());
        return m;
    }

    private Map<String, Object> adminFullView(Entities.Product p, Entities.ProductCategory cat) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("categoryId", p.getCategoryId());
        m.put("categoryName", cat == null ? null : cat.getName());
        m.put("name", p.getName());
        m.put("subtitle", p.getSubtitle());
        m.put("brand", p.getBrand());
        m.put("price", p.getPrice());
        m.put("originalPrice", p.getOriginalPrice());
        m.put("stock", p.getStock());
        m.put("unit", p.getUnit());
        m.put("mainImage", p.getMainImage());
        m.put("images", JsonUtils.parseList(p.getImages(), String.class));
        m.put("description", p.getDescription());
        m.put("tags", JsonUtils.parseList(p.getTags(), String.class));
        m.put("attributes", parseAttributes(p.getAttributes()));
        m.put("searchText", p.getSearchText());
        m.put("status", p.getStatus());
        m.put("salesCount", p.getSalesCount());
        m.put("favoriteCount", p.getFavoriteCount());
        m.put("reviewCount", p.getReviewCount());
        m.put("ratingAvg", p.getRatingAvg());
        m.put("version", p.getVersion());
        m.put("createdAt", p.getCreatedAt());
        m.put("updatedAt", p.getUpdatedAt());
        return m;
    }

    private List<Map<String, Object>> parseAttributes(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return JsonUtils.MAPPER.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
