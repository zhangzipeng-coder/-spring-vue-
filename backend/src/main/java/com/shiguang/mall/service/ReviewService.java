package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ReviewService {
    private final ReviewMapper reviewMapper;
    private final OrderItemMapper orderItemMapper;
    private final TradeOrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final BehaviorService behaviorService;

    public ReviewService(ReviewMapper reviewMapper, OrderItemMapper orderItemMapper, TradeOrderMapper orderMapper,
                         ProductMapper productMapper, UserMapper userMapper, BehaviorService behaviorService) {
        this.reviewMapper = reviewMapper;
        this.orderItemMapper = orderItemMapper;
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
        this.behaviorService = behaviorService;
    }

    @Transactional
    public Map<String, Object> create(Long userId, Dtos.ReviewCreateReq req) {
        Entities.OrderItem oi = orderItemMapper.selectById(req.orderItemId());
        if (oi == null) throw BizException.conflict("REVIEW_NOT_ALLOWED", "订单项不存在或无权评价");
        Entities.TradeOrder order = orderMapper.selectById(oi.getOrderId());
        if (order == null || !Objects.equals(order.getUserId(), userId) || !"COMPLETED".equals(order.getStatus())) {
            throw BizException.conflict("REVIEW_NOT_ALLOWED", "仅已完成订单的本人订单项可评价");
        }
        Entities.Review existing = reviewMapper.selectOne(Wrappers.<Entities.Review>lambdaQuery()
                .eq(Entities.Review::getOrderItemId, req.orderItemId()));
        if (existing != null) throw BizException.conflict("REVIEW_ALREADY_EXISTS", "该订单项已评价");
        List<String> images = req.images() == null ? List.of() : req.images();
        if (images.size() > 3) throw BizException.validation("最多上传 3 张图片");
        for (String img : images) {
            if (img == null || !img.startsWith("/uploads/")) throw BizException.validation("评价图片仅支持站内上传地址");
        }
        LocalDateTime now = LocalDateTime.now();
        Entities.Review r = new Entities.Review();
        r.setOrderItemId(oi.getId());
        r.setOrderId(order.getId());
        r.setUserId(userId);
        r.setProductId(oi.getProductId());
        r.setRating(req.rating());
        r.setContent(req.content().trim());
        r.setImages(images.isEmpty() ? null : JsonUtils.toJson(images));
        r.setAnonymous(Boolean.TRUE.equals(req.anonymous()) ? 1 : 0);
        r.setStatus("VISIBLE");
        r.setCreatedAt(now);
        r.setUpdatedAt(now);
        try {
            reviewMapper.insert(r);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw BizException.conflict("REVIEW_ALREADY_EXISTS", "该订单项已评价");
        }
        recalcProduct(oi.getProductId());
        behaviorService.recordAfterCommit(userId, "REVIEW", oi.getProductId(), "ORDER", null, null, null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("orderItemId", r.getOrderItemId());
        m.put("productId", r.getProductId());
        m.put("rating", r.getRating());
        m.put("content", r.getContent());
        m.put("images", images);
        m.put("anonymous", Integer.valueOf(1).equals(r.getAnonymous()));
        m.put("status", r.getStatus());
        m.put("createdAt", r.getCreatedAt());
        return m;
    }

    public PageResult<Map<String, Object>> myReviews(Long userId, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.Review> mp = new Page<>(p, s);
        IPage<Entities.Review> result = reviewMapper.selectPage(mp, Wrappers.<Entities.Review>lambdaQuery()
                .eq(Entities.Review::getUserId, userId).orderByDesc(Entities.Review::getCreatedAt).orderByDesc(Entities.Review::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.Review r : result.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            Entities.OrderItem oi = orderItemMapper.selectById(r.getOrderItemId());
            Entities.TradeOrder order = orderMapper.selectById(r.getOrderId());
            m.put("id", r.getId());
            m.put("orderId", r.getOrderId());
            m.put("orderNo", order == null ? null : order.getOrderNo());
            m.put("productId", r.getProductId());
            m.put("productName", oi == null ? null : oi.getProductName());
            m.put("productImage", oi == null ? null : oi.getProductImage());
            m.put("rating", r.getRating());
            m.put("content", r.getContent());
            m.put("images", JsonUtils.parseList(r.getImages(), String.class));
            m.put("anonymous", Integer.valueOf(1).equals(r.getAnonymous()));
            m.put("status", r.getStatus());
            m.put("createdAt", r.getCreatedAt());
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public PageResult<Map<String, Object>> adminList(String productKeyword, Integer rating, String status, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        var qw = Wrappers.<Entities.Review>lambdaQuery()
                .eq(rating != null, Entities.Review::getRating, rating)
                .eq(status != null && !status.isBlank(), Entities.Review::getStatus, status)
                .orderByDesc(Entities.Review::getCreatedAt).orderByDesc(Entities.Review::getId);
        if (productKeyword != null && !productKeyword.isBlank()) {
            List<Long> pids = productMapper.selectList(Wrappers.<Entities.Product>lambdaQuery()
                            .like(Entities.Product::getName, productKeyword.trim()))
                    .stream().map(Entities.Product::getId).toList();
            if (pids.isEmpty()) return new PageResult<>(List.of(), 0, p, s);
            qw.in(Entities.Review::getProductId, pids);
        }
        Page<Entities.Review> mp = new Page<>(p, s);
        IPage<Entities.Review> result = reviewMapper.selectPage(mp, qw);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.Review r : result.getRecords()) list.add(adminView(r));
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    @Transactional
    public Map<String, Object> adminUpdateStatus(Long reviewId, String status) {
        if (!"VISIBLE".equals(status) && !"HIDDEN".equals(status)) throw BizException.validation("评价状态不合法");
        Entities.Review r = reviewMapper.selectById(reviewId);
        if (r == null) throw BizException.notFound("评价不存在");
        r.setStatus(status);
        r.setUpdatedAt(LocalDateTime.now());
        reviewMapper.updateById(r);
        Entities.Product product = recalcProduct(r.getProductId());
        Map<String, Object> prod = new LinkedHashMap<>();
        prod.put("ratingAvg", product.getRatingAvg());
        prod.put("reviewCount", product.getReviewCount());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("review", adminView(reviewMapper.selectById(reviewId)));
        result.put("product", prod);
        return result;
    }

    private Entities.Product recalcProduct(Long productId) {
        List<Entities.Review> visible = reviewMapper.selectList(Wrappers.<Entities.Review>lambdaQuery()
                .eq(Entities.Review::getProductId, productId).eq(Entities.Review::getStatus, "VISIBLE"));
        int count = visible.size();
        BigDecimal avg = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (count > 0) {
            int sum = visible.stream().mapToInt(Entities.Review::getRating).sum();
            avg = BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
        }
        productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                .eq(Entities.Product::getId, productId)
                .set(Entities.Product::getReviewCount, count)
                .set(Entities.Product::getRatingAvg, avg));
        Entities.Product p = productMapper.selectById(productId);
        return p == null ? new Entities.Product() : p;
    }

    private Map<String, Object> adminView(Entities.Review r) {
        Map<String, Object> m = new LinkedHashMap<>();
        Entities.Product product = productMapper.selectById(r.getProductId());
        Entities.TradeOrder order = orderMapper.selectById(r.getOrderId());
        Entities.User user = userMapper.selectById(r.getUserId());
        m.put("id", r.getId());
        m.put("productId", r.getProductId());
        m.put("productName", product == null ? null : product.getName());
        m.put("orderNo", order == null ? null : order.getOrderNo());
        m.put("userId", r.getUserId());
        m.put("username", user == null ? null : user.getUsername());
        m.put("rating", r.getRating());
        m.put("content", r.getContent());
        m.put("images", JsonUtils.parseList(r.getImages(), String.class));
        m.put("anonymous", Integer.valueOf(1).equals(r.getAnonymous()));
        m.put("status", r.getStatus());
        m.put("createdAt", r.getCreatedAt());
        return m;
    }
}
