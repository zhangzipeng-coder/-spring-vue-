package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.FavoriteMapper;
import com.shiguang.mall.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class FavoriteService {
    private final FavoriteMapper favoriteMapper;
    private final ProductMapper productMapper;
    private final CartService cartService;
    private final BehaviorService behaviorService;

    public FavoriteService(FavoriteMapper favoriteMapper, ProductMapper productMapper, CartService cartService, BehaviorService behaviorService) {
        this.favoriteMapper = favoriteMapper;
        this.productMapper = productMapper;
        this.cartService = cartService;
        this.behaviorService = behaviorService;
    }

    public PageResult<Map<String, Object>> list(Long userId, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.Favorite> mp = new Page<>(p, s);
        IPage<Entities.Favorite> result = favoriteMapper.selectPage(mp, Wrappers.<Entities.Favorite>lambdaQuery()
                .eq(Entities.Favorite::getUserId, userId)
                .orderByDesc(Entities.Favorite::getCreatedAt).orderByDesc(Entities.Favorite::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.Favorite f : result.getRecords()) {
            Entities.Product pdt = productMapper.selectById(f.getProductId());
            if (pdt == null || pdt.getDeletedAt() != null) continue;
            String reason = cartService.invalidReason(pdt, 1);
            boolean available = reason == null;
            if ("STOCK_NOT_ENOUGH".equals(reason)) { available = false; }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("productId", pdt.getId());
            m.put("name", pdt.getName());
            m.put("subtitle", pdt.getSubtitle());
            m.put("mainImage", pdt.getMainImage());
            m.put("price", pdt.getPrice());
            m.put("stock", pdt.getStock());
            m.put("available", available);
            m.put("invalidReason", reason);
            m.put("favoritedAt", f.getCreatedAt());
            m.put("categoryId", pdt.getCategoryId());
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    @Transactional
    public Map<String, Object> add(Long userId, Long productId) {
        Entities.Product p = productMapper.selectById(productId);
        if (p == null || p.getDeletedAt() != null) throw BizException.notFound("商品不存在");
        Entities.Favorite existing = favoriteMapper.selectOne(Wrappers.<Entities.Favorite>lambdaQuery()
                .eq(Entities.Favorite::getUserId, userId).eq(Entities.Favorite::getProductId, productId));
        if (existing != null) return Map.of("favorited", true);
        Entities.Favorite f = new Entities.Favorite();
        f.setUserId(userId);
        f.setProductId(productId);
        f.setCreatedAt(LocalDateTime.now());
        try {
            favoriteMapper.insert(f);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            return Map.of("favorited", true);
        }
        productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                .eq(Entities.Product::getId, productId)
                .setSql("favorite_count = favorite_count + 1"));
        behaviorService.recordAfterCommit(userId, "FAVORITE", productId, "PRODUCT_DETAIL", null, null, null);
        return Map.of("favorited", true);
    }

    @Transactional
    public Map<String, Object> remove(Long userId, Long productId) {
        int deleted = favoriteMapper.delete(Wrappers.<Entities.Favorite>lambdaQuery()
                .eq(Entities.Favorite::getUserId, userId).eq(Entities.Favorite::getProductId, productId));
        if (deleted > 0) {
            productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                    .eq(Entities.Product::getId, productId)
                    .setSql("favorite_count = GREATEST(0, favorite_count - 1)"));
        }
        return Map.of("favorited", false);
    }
}
