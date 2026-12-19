package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.CartItemMapper;
import com.shiguang.mall.mapper.ProductCategoryMapper;
import com.shiguang.mall.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CartService {
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final BehaviorService behaviorService;

    public CartService(CartItemMapper cartItemMapper, ProductMapper productMapper, ProductCategoryMapper categoryMapper,
                       BehaviorService behaviorService) {
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.behaviorService = behaviorService;
    }

    public Map<String, Object> getCart(Long userId) {
        List<Entities.CartItem> items = cartItemMapper.selectList(Wrappers.<Entities.CartItem>lambdaQuery()
                .eq(Entities.CartItem::getUserId, userId).orderByDesc(Entities.CartItem::getUpdatedAt).orderByDesc(Entities.CartItem::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        int totalQuantity = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Entities.CartItem ci : items) {
            Entities.Product p = productMapper.selectById(ci.getProductId());
            if (p == null || p.getDeletedAt() != null) continue;
            String reason = invalidReason(p, ci.getQuantity());
            boolean available = reason == null;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ci.getId());
            m.put("productId", p.getId());
            m.put("name", p.getName());
            m.put("subtitle", p.getSubtitle());
            m.put("mainImage", p.getMainImage());
            m.put("price", p.getPrice());
            m.put("stock", p.getStock());
            m.put("quantity", ci.getQuantity());
            m.put("available", available);
            m.put("reason", reason);
            list.add(m);
            if (available) {
                totalQuantity += ci.getQuantity();
                totalAmount = totalAmount.add(p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", list);
        result.put("totalQuantity", totalQuantity);
        result.put("totalAmount", totalAmount.setScale(2, java.math.RoundingMode.HALF_UP));
        return result;
    }

    /** 返回不可购买原因；可购买返回 null。 */
    public String invalidReason(Entities.Product p, int quantity) {
        if (p == null || p.getDeletedAt() != null || !"ON_SALE".equals(p.getStatus())) return "OFF_SHELF";
        Entities.ProductCategory c = categoryMapper.selectById(p.getCategoryId());
        Entities.ProductCategory parent = c == null ? null : categoryMapper.selectById(c.getParentId());
        if (c == null || c.getDeletedAt() != null || !"ENABLED".equals(c.getStatus())
                || parent == null || parent.getDeletedAt() != null || !"ENABLED".equals(parent.getStatus())) return "OFF_SHELF";
        int stock = p.getStock() == null ? 0 : p.getStock();
        if (stock <= 0) return "SOLD_OUT";
        if (stock < quantity) return "STOCK_NOT_ENOUGH";
        return null;
    }

    @Transactional
    public Map<String, Object> add(Long userId, Long productId, int quantity) {
        if (quantity < 1 || quantity > 99) throw BizException.validation("数量需为 1-99");
        Entities.Product p = productMapper.selectById(productId);
        if (p == null || p.getDeletedAt() != null) throw BizException.notFound("商品不存在");
        Entities.ProductCategory c = categoryMapper.selectById(p.getCategoryId());
        Entities.ProductCategory pc = c == null ? null : categoryMapper.selectById(c.getParentId());
        if (!"ON_SALE".equals(p.getStatus()) || c == null || c.getDeletedAt() != null || !"ENABLED".equals(c.getStatus())
                || pc == null || pc.getDeletedAt() != null || !"ENABLED".equals(pc.getStatus())) {
            throw BizException.conflict("PRODUCT_NOT_AVAILABLE", "商品已下架或暂不可购买");
        }
        int stock = p.getStock() == null ? 0 : p.getStock();
        Entities.CartItem existing = cartItemMapper.selectOne(Wrappers.<Entities.CartItem>lambdaQuery()
                .eq(Entities.CartItem::getUserId, userId).eq(Entities.CartItem::getProductId, productId));
        LocalDateTime now = LocalDateTime.now();
        long cartId;
        if (existing != null) {
            int newQty = existing.getQuantity() + quantity;
            if (newQty > 99) throw BizException.validation("同一商品数量不能超过 99");
            if (newQty > stock) throw BizException.conflict("STOCK_NOT_ENOUGH", "库存不足");
            existing.setQuantity(newQty);
            existing.setUpdatedAt(now);
            cartItemMapper.updateById(existing);
            cartId = existing.getId();
        } else {
            Long count = cartItemMapper.selectCount(Wrappers.<Entities.CartItem>lambdaQuery().eq(Entities.CartItem::getUserId, userId));
            if (count != null && count >= 50) throw BizException.conflict("CART_LIMIT_EXCEEDED", "购物车最多添加 50 种商品");
            if (stock <= 0 || quantity > stock) throw BizException.conflict("STOCK_NOT_ENOUGH", "库存不足");
            Entities.CartItem ci = new Entities.CartItem();
            ci.setUserId(userId);
            ci.setProductId(productId);
            ci.setQuantity(quantity);
            ci.setCreatedAt(now);
            ci.setUpdatedAt(now);
            try {
                cartItemMapper.insert(ci);
                cartId = ci.getId();
            } catch (org.springframework.dao.DuplicateKeyException e) {
                Entities.CartItem again = cartItemMapper.selectOne(Wrappers.<Entities.CartItem>lambdaQuery()
                        .eq(Entities.CartItem::getUserId, userId).eq(Entities.CartItem::getProductId, productId));
                int newQty = again.getQuantity() + quantity;
                if (newQty > 99) throw BizException.validation("同一商品数量不能超过 99");
                if (newQty > stock) throw BizException.conflict("STOCK_NOT_ENOUGH", "库存不足");
                again.setQuantity(newQty);
                again.setUpdatedAt(now);
                cartItemMapper.updateById(again);
                cartId = again.getId();
            }
        }
        behaviorService.recordAfterCommit(userId, "CART", productId, "CART", null, null, null);
        return cartItemResponse(cartId, userId);
    }

    @Transactional
    public Map<String, Object> update(Long userId, Long itemId, int quantity) {
        if (quantity < 1 || quantity > 99) throw BizException.validation("数量需为 1-99");
        Entities.CartItem ci = cartItemMapper.selectOne(Wrappers.<Entities.CartItem>lambdaQuery()
                .eq(Entities.CartItem::getId, itemId).eq(Entities.CartItem::getUserId, userId));
        if (ci == null) throw BizException.notFound("购物车项不存在");
        Entities.Product p = productMapper.selectById(ci.getProductId());
        if (p == null || p.getDeletedAt() != null || !"ON_SALE".equals(p.getStatus())) {
            throw BizException.conflict("PRODUCT_NOT_AVAILABLE", "商品已下架或暂不可购买");
        }
        String reason = invalidReason(p, quantity);
        if ("STOCK_NOT_ENOUGH".equals(reason) || "SOLD_OUT".equals(reason)) throw BizException.conflict("STOCK_NOT_ENOUGH", "库存不足");
        if (reason != null) throw BizException.conflict("PRODUCT_NOT_AVAILABLE", "商品已下架或暂不可购买");
        boolean increased = quantity > ci.getQuantity();
        ci.setQuantity(quantity);
        ci.setUpdatedAt(LocalDateTime.now());
        cartItemMapper.updateById(ci);
        if (increased) behaviorService.recordAfterCommit(userId, "CART", ci.getProductId(), "CART", null, null, null);
        return cartItemResponse(ci.getId(), userId);
    }

    @Transactional
    public void delete(Long userId, Long itemId) {
        cartItemMapper.delete(Wrappers.<Entities.CartItem>lambdaQuery()
                .eq(Entities.CartItem::getId, itemId).eq(Entities.CartItem::getUserId, userId));
    }

    private Map<String, Object> cartItemResponse(Long cartId, Long userId) {
        Entities.CartItem ci = cartItemMapper.selectOne(Wrappers.<Entities.CartItem>lambdaQuery()
                .eq(Entities.CartItem::getId, cartId).eq(Entities.CartItem::getUserId, userId));
        Map<String, Object> m = new LinkedHashMap<>();
        if (ci == null) return m;
        Entities.Product p = productMapper.selectById(ci.getProductId());
        m.put("id", ci.getId());
        m.put("productId", ci.getProductId());
        m.put("quantity", ci.getQuantity());
        if (p != null) {
            String reason = invalidReason(p, ci.getQuantity());
            m.put("name", p.getName());
            m.put("subtitle", p.getSubtitle());
            m.put("mainImage", p.getMainImage());
            m.put("price", p.getPrice());
            m.put("stock", p.getStock());
            m.put("available", reason == null);
            m.put("reason", reason);
        }
        return m;
    }
}
