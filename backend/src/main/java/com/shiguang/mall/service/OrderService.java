package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.DateUtils;
import com.shiguang.mall.common.Ids;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class OrderService {
    private static final Pattern IDEMPOTENCY = Pattern.compile("^[A-Za-z0-9_-]{16,64}$");

    private final TradeOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper logMapper;
    private final UserAddressMapper addressMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ReviewMapper reviewMapper;
    private final BehaviorService behaviorService;

    public OrderService(TradeOrderMapper orderMapper, OrderItemMapper orderItemMapper, OrderStatusLogMapper logMapper,
                        UserAddressMapper addressMapper, CartItemMapper cartItemMapper, ProductMapper productMapper,
                        ProductCategoryMapper categoryMapper, UserMapper userMapper, ReviewMapper reviewMapper,
                        BehaviorService behaviorService) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.logMapper = logMapper;
        this.addressMapper = addressMapper;
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.userMapper = userMapper;
        this.reviewMapper = reviewMapper;
        this.behaviorService = behaviorService;
    }

    public Map<String, Object> findByIdempotency(Long userId, String key) {
        Entities.TradeOrder order = orderMapper.selectOne(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .eq(Entities.TradeOrder::getUserId, userId).eq(Entities.TradeOrder::getIdempotencyKey, key));
        return order == null ? null : createResponse(order);
    }

    @Transactional
    public Map<String, Object> create(Long userId, String idempotencyKey, Dtos.CreateOrderReq req) {
        if (idempotencyKey == null || !IDEMPOTENCY.matcher(idempotencyKey).matches()) {
            throw BizException.validation("Idempotency-Key 请求头缺失或格式不合法（16-64 位字母数字、连字符或下划线）");
        }
        Entities.TradeOrder existed = orderMapper.selectOne(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .eq(Entities.TradeOrder::getUserId, userId).eq(Entities.TradeOrder::getIdempotencyKey, idempotencyKey));
        if (existed != null) return createResponse(existed);
        Entities.UserAddress address = addressMapper.selectOne(Wrappers.<Entities.UserAddress>lambdaQuery()
                .eq(Entities.UserAddress::getId, req.addressId()).eq(Entities.UserAddress::getUserId, userId));
        if (address == null) throw BizException.notFound("收货地址不存在");
        String source = req.source();
        if (!"CART".equals(source) && !"DIRECT".equals(source)) throw BizException.validation("下单来源只能为 CART 或 DIRECT");
        if (req.remark() != null && req.remark().length() > 200) throw BizException.validation("备注不能超过 200 字");

        List<Line> lines = new ArrayList<>();
        List<Long> cartIds = new ArrayList<>();
        if ("CART".equals(source)) {
            List<Long> ids = req.cartItemIds();
            if (ids == null || ids.isEmpty()) throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "ORDER_EMPTY_ITEMS", "订单没有商品行");
            cartIds = new ArrayList<>(new LinkedHashSet<>(ids));
            if (cartIds.size() > 50) throw BizException.validation("单次下单最多 50 个商品行");
            List<Entities.CartItem> cartItems = cartItemMapper.selectList(Wrappers.<Entities.CartItem>lambdaQuery()
                    .eq(Entities.CartItem::getUserId, userId).in(Entities.CartItem::getId, cartIds));
            if (cartItems.size() != cartIds.size()) throw BizException.conflict("CART_ITEM_NOT_FOUND", "购物车项不存在或不属于当前用户");
            for (Entities.CartItem ci : cartItems) {
                Entities.Product p = productMapper.selectById(ci.getProductId());
                validateBuyable(p, ci.getQuantity());
                lines.add(new Line(p, ci.getQuantity()));
            }
        } else {
            List<Dtos.OrderItemReq> items = req.items();
            if (items == null || items.isEmpty()) throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "ORDER_EMPTY_ITEMS", "订单没有商品行");
            if (items.size() > 50) throw BizException.validation("单次下单最多 50 个商品行");
            Set<Long> seen = new HashSet<>();
            for (Dtos.OrderItemReq it : items) {
                if (it == null || it.productId() == null) throw BizException.validation("商品不能为空");
                if (!seen.add(it.productId())) throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "ORDER_DUPLICATE_PRODUCT", "订单内同一商品不能重复出现");
                int qty = it.quantity() == null ? 0 : it.quantity();
                if (qty < 1 || qty > 99) throw BizException.validation("购买数量需为 1-99");
                Entities.Product p = productMapper.selectById(it.productId());
                validateBuyable(p, qty);
                lines.add(new Line(p, qty));
            }
        }
        lines.sort(Comparator.comparing(l -> l.product.getId()));
        BigDecimal total = BigDecimal.ZERO;
        for (Line line : lines) {
            int updated = productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                    .eq(Entities.Product::getId, line.product.getId())
                    .eq(Entities.Product::getStatus, "ON_SALE")
                    .isNull(Entities.Product::getDeletedAt)
                    .ge(Entities.Product::getStock, line.quantity)
                    .setSql("stock = stock - " + line.quantity + ", version = version + 1"));
            if (updated != 1) {
                Entities.Product latest = productMapper.selectById(line.product.getId());
                if (latest == null || latest.getDeletedAt() != null || !"ON_SALE".equals(latest.getStatus())) {
                    throw BizException.conflict("PRODUCT_NOT_AVAILABLE", "商品「" + line.product.getName() + "」已下架");
                }
                throw BizException.conflict("STOCK_NOT_ENOUGH", "商品「" + line.product.getName() + "」库存不足");
            }
            total = total.add(line.product.getPrice().multiply(BigDecimal.valueOf(line.quantity)));
        }
        total = total.setScale(2, RoundingMode.HALF_UP);
        LocalDateTime now = LocalDateTime.now();
        Entities.TradeOrder order = new Entities.TradeOrder();
        order.setOrderNo(Ids.orderNo());
        order.setUserId(userId);
        order.setIdempotencyKey(idempotencyKey);
        order.setStatus("PENDING_PAYMENT");
        order.setTotalAmount(total);
        order.setReceiverName(address.getReceiverName());
        order.setReceiverPhone(address.getPhone());
        order.setReceiverAddress(address.getProvince() + address.getCity() + address.getDistrict() + address.getDetailAddress());
        order.setRemark(req.remark() == null || req.remark().isBlank() ? null : req.remark().trim());
        order.setExpiresAt(now.plusMinutes(30));
        order.setVersion(0);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);
        for (Line line : lines) {
            Entities.Product p = line.product;
            Entities.OrderItem oi = new Entities.OrderItem();
            oi.setOrderId(order.getId());
            oi.setProductId(p.getId());
            oi.setProductName(p.getName());
            oi.setProductImage(p.getMainImage());
            oi.setCategoryId(p.getCategoryId());
            oi.setPrice(p.getPrice());
            oi.setQuantity(line.quantity);
            oi.setSubtotal(p.getPrice().multiply(BigDecimal.valueOf(line.quantity)).setScale(2, RoundingMode.HALF_UP));
            oi.setCreatedAt(now);
            orderItemMapper.insert(oi);
        }
        addLog(order.getId(), null, "PENDING_PAYMENT", "USER", userId, "用户提交订单", now);
        if ("CART".equals(source)) {
            cartItemMapper.delete(Wrappers.<Entities.CartItem>lambdaQuery()
                    .eq(Entities.CartItem::getUserId, userId).in(Entities.CartItem::getId, cartIds));
        }
        return createResponse(order);
    }

    private void validateBuyable(Entities.Product p, int qty) {
        if (p == null || p.getDeletedAt() != null) throw BizException.conflict("PRODUCT_NOT_AVAILABLE", "商品不存在或已下架");
        Entities.ProductCategory c = categoryMapper.selectById(p.getCategoryId());
        Entities.ProductCategory pc = c == null ? null : categoryMapper.selectById(c.getParentId());
        if (!"ON_SALE".equals(p.getStatus()) || c == null || c.getDeletedAt() != null || !"ENABLED".equals(c.getStatus())
                || pc == null || pc.getDeletedAt() != null || !"ENABLED".equals(pc.getStatus())) {
            throw BizException.conflict("PRODUCT_NOT_AVAILABLE", "商品「" + p.getName() + "」已下架或暂不可购买");
        }
        int stock = p.getStock() == null ? 0 : p.getStock();
        if (stock <= 0) throw BizException.conflict("STOCK_NOT_ENOUGH", "商品「" + p.getName() + "」已售罄");
        if (stock < qty) throw BizException.conflict("STOCK_NOT_ENOUGH", "商品「" + p.getName() + "」库存不足");
    }

    private record Line(Entities.Product product, int quantity) {}

    private Map<String, Object> createResponse(Entities.TradeOrder order) {
        List<Entities.OrderItem> items = items(order.getId());
        Set<Long> reviewed = reviewedItemIds(items);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", order.getId());
        m.put("orderNo", order.getOrderNo());
        m.put("status", order.getStatus());
        m.put("totalAmount", order.getTotalAmount());
        m.put("expiresAt", order.getExpiresAt());
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.OrderItem oi : items) {
            Map<String, Object> im = new LinkedHashMap<>();
            if (order.getStatus() != null) {
                im.put("id", oi.getId());
                im.put("productId", oi.getProductId());
                im.put("productName", oi.getProductName());
                im.put("productImage", oi.getProductImage());
                im.put("categoryId", oi.getCategoryId());
                im.put("price", oi.getPrice());
                im.put("quantity", oi.getQuantity());
                im.put("subtotal", oi.getSubtotal());
                im.put("reviewed", reviewed.contains(oi.getId()));
                im.put("reviewId", null);
            }
            list.add(im);
        }
        m.put("items", list);
        return m;
    }

    @Transactional
    public Map<String, Object> pay(Long userId, Long orderId) {
        Entities.TradeOrder order = requireOwn(userId, orderId);
        LocalDateTime now = LocalDateTime.now();
        if (!"PENDING_PAYMENT".equals(order.getStatus())) throw BizException.conflict("ORDER_STATUS_INVALID", "当前订单状态不可支付");
        if (order.getExpiresAt() != null && order.getExpiresAt().isBefore(now)) throw BizException.conflict("ORDER_EXPIRED", "订单已超过支付时限");
        int rows = orderMapper.update(null, Wrappers.<Entities.TradeOrder>lambdaUpdate()
                .eq(Entities.TradeOrder::getId, orderId).eq(Entities.TradeOrder::getUserId, userId)
                .eq(Entities.TradeOrder::getStatus, "PENDING_PAYMENT")
                .ge(Entities.TradeOrder::getExpiresAt, now)
                .set(Entities.TradeOrder::getStatus, "PAID")
                .set(Entities.TradeOrder::getPaidAt, now)
                .setSql("version = version + 1")
                .set(Entities.TradeOrder::getUpdatedAt, now));
        if (rows == 0) {
            Entities.TradeOrder latest = orderMapper.selectById(orderId);
            if (latest != null && latest.getExpiresAt() != null && latest.getExpiresAt().isBefore(now) && "PENDING_PAYMENT".equals(latest.getStatus())) {
                throw BizException.conflict("ORDER_EXPIRED", "订单已超过支付时限");
            }
            throw BizException.conflict("ORDER_STATUS_INVALID", "当前订单状态不可支付");
        }
        List<Entities.OrderItem> items = items(orderId);
        for (Entities.OrderItem oi : items) {
            productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                    .eq(Entities.Product::getId, oi.getProductId()).setSql("sales_count = sales_count + " + oi.getQuantity()));
            for (int i = 0; i < oi.getQuantity(); i++) {
                behaviorService.recordAfterCommit(userId, "PURCHASE", oi.getProductId(), "ORDER", null, null, null);
            }
        }
        addLog(orderId, "PENDING_PAYMENT", "PAID", "USER", userId, "用户模拟支付成功", now);
        return actionResponse(orderMapper.selectById(orderId), userId, false);
    }

    @Transactional
    public Map<String, Object> cancelByUser(Long userId, Long orderId, String reason) {
        Entities.TradeOrder order = requireOwn(userId, orderId);
        String from = order.getStatus();
        if (!"PENDING_PAYMENT".equals(from) && !"PAID".equals(from)) throw BizException.conflict("ORDER_STATUS_INVALID", "当前订单状态不可取消");
        String cancelReason = reason == null || reason.isBlank() ? "用户取消订单" : reason.trim();
        if (cancelReason.length() > 200) throw BizException.validation("取消原因不能超过 200 字");
        doCancel(order, from, cancelReason, "USER", userId, true, "");
        return actionResponse(orderMapper.selectById(orderId), userId, false);
    }

    @Transactional
    public Map<String, Object> cancelByAdmin(Long adminId, Long orderId, String reason) {
        if (reason == null || reason.isBlank() || reason.trim().length() > 200) throw BizException.validation("取消原因长度需为 1-200 字");
        Entities.TradeOrder order = orderMapper.selectById(orderId);
        if (order == null) throw BizException.notFound("订单不存在");
        String from = order.getStatus();
        if (!"PENDING_PAYMENT".equals(from) && !"PAID".equals(from)) throw BizException.conflict("ORDER_STATUS_INVALID", "当前订单状态不可取消");
        doCancel(order, from, reason.trim(), "ADMIN", adminId, false, "管理员取消");
        return adminSummary(orderMapper.selectById(orderId));
    }

    private void doCancel(Entities.TradeOrder order, String from, String reason, String operatorType, Long operatorId,
                          boolean userAction, String prefix) {
        LocalDateTime now = LocalDateTime.now();
        int rows = orderMapper.update(null, Wrappers.<Entities.TradeOrder>lambdaUpdate()
                .eq(Entities.TradeOrder::getId, order.getId()).eq(Entities.TradeOrder::getStatus, from)
                .set(Entities.TradeOrder::getStatus, "CANCELLED")
                .set(Entities.TradeOrder::getCancelledAt, now)
                .set(Entities.TradeOrder::getCancelReason, reason)
                .setSql("version = version + 1")
                .set(Entities.TradeOrder::getUpdatedAt, now));
        if (rows == 0) throw BizException.conflict("ORDER_STATUS_INVALID", "订单状态已变化，请刷新后重试");
        List<Entities.OrderItem> items = items(order.getId());
        for (Entities.OrderItem oi : items) {
            productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                    .eq(Entities.Product::getId, oi.getProductId()).setSql("stock = stock + " + oi.getQuantity()));
            if ("PAID".equals(from)) {
                productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                        .eq(Entities.Product::getId, oi.getProductId()).setSql("sales_count = GREATEST(0, sales_count - " + oi.getQuantity() + ")"));
            }
        }
        String remark;
        if ("PAID".equals(from)) {
            remark = userAction ? "用户取消已支付订单（模拟退款）" : "管理员取消已支付订单（模拟退款）：" + reason;
        } else {
            remark = userAction ? ("用户取消未支付订单" + ("用户取消订单".equals(reason) ? "" : "：" + reason)) : "管理员取消未支付订单：" + reason;
        }
        if (remark.length() > 200) remark = remark.substring(0, 200);
        addLog(order.getId(), from, "CANCELLED", operatorType, operatorId, remark, now);
    }

    /** 由超时调度器逐单调用；返回是否取消成功。 */
    @Transactional
    public boolean cancelExpired(Long orderId) {
        Entities.TradeOrder order = orderMapper.selectById(orderId);
        if (order == null || !"PENDING_PAYMENT".equals(order.getStatus())) return false;
        LocalDateTime now = LocalDateTime.now();
        if (order.getExpiresAt() == null || !order.getExpiresAt().isBefore(now)) return false;
        int rows = orderMapper.update(null, Wrappers.<Entities.TradeOrder>lambdaUpdate()
                .eq(Entities.TradeOrder::getId, orderId).eq(Entities.TradeOrder::getStatus, "PENDING_PAYMENT")
                .lt(Entities.TradeOrder::getExpiresAt, now)
                .set(Entities.TradeOrder::getStatus, "CANCELLED")
                .set(Entities.TradeOrder::getCancelledAt, now)
                .set(Entities.TradeOrder::getCancelReason, "TIMEOUT")
                .setSql("version = version + 1")
                .set(Entities.TradeOrder::getUpdatedAt, now));
        if (rows == 0) return false;
        for (Entities.OrderItem oi : items(orderId)) {
            productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate()
                    .eq(Entities.Product::getId, oi.getProductId()).setSql("stock = stock + " + oi.getQuantity()));
        }
        addLog(orderId, "PENDING_PAYMENT", "CANCELLED", "SYSTEM", null, "支付超时自动取消", now);
        return true;
    }

    public List<Long> findExpiredPendingIds() {
        List<Entities.TradeOrder> list = orderMapper.selectList(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .eq(Entities.TradeOrder::getStatus, "PENDING_PAYMENT")
                .lt(Entities.TradeOrder::getExpiresAt, LocalDateTime.now()));
        return list.stream().map(Entities.TradeOrder::getId).toList();
    }

    @Transactional
    public Map<String, Object> ship(Long adminId, Long orderId, Dtos.ShipReq req) {
        Entities.TradeOrder order = orderMapper.selectById(orderId);
        if (order == null) throw BizException.notFound("订单不存在");
        if (!"PAID".equals(order.getStatus())) throw BizException.conflict("ORDER_STATUS_INVALID", "仅待发货订单可发货");
        LocalDateTime now = LocalDateTime.now();
        String company = req.shippingCompany().trim();
        String trackingNo = req.trackingNo().trim();
        int rows = orderMapper.update(null, Wrappers.<Entities.TradeOrder>lambdaUpdate()
                .eq(Entities.TradeOrder::getId, orderId).eq(Entities.TradeOrder::getStatus, "PAID")
                .set(Entities.TradeOrder::getStatus, "SHIPPED")
                .set(Entities.TradeOrder::getShippingCompany, company)
                .set(Entities.TradeOrder::getTrackingNo, trackingNo)
                .set(Entities.TradeOrder::getShippedAt, now)
                .setSql("version = version + 1")
                .set(Entities.TradeOrder::getUpdatedAt, now));
        if (rows == 0) throw BizException.conflict("ORDER_STATUS_INVALID", "订单状态已变化，请刷新后重试");
        addLog(orderId, "PAID", "SHIPPED", "ADMIN", adminId, "管理员发货：" + company + " " + trackingNo, now);
        return adminSummary(orderMapper.selectById(orderId));
    }

    @Transactional
    public Map<String, Object> confirm(Long userId, Long orderId) {
        Entities.TradeOrder order = requireOwn(userId, orderId);
        if (!"SHIPPED".equals(order.getStatus())) throw BizException.conflict("ORDER_STATUS_INVALID", "仅已发货订单可确认收货");
        LocalDateTime now = LocalDateTime.now();
        int rows = orderMapper.update(null, Wrappers.<Entities.TradeOrder>lambdaUpdate()
                .eq(Entities.TradeOrder::getId, orderId).eq(Entities.TradeOrder::getUserId, userId)
                .eq(Entities.TradeOrder::getStatus, "SHIPPED")
                .set(Entities.TradeOrder::getStatus, "COMPLETED")
                .set(Entities.TradeOrder::getCompletedAt, now)
                .setSql("version = version + 1")
                .set(Entities.TradeOrder::getUpdatedAt, now));
        if (rows == 0) throw BizException.conflict("ORDER_STATUS_INVALID", "订单状态已变化，请刷新后重试");
        addLog(orderId, "SHIPPED", "COMPLETED", "USER", userId, "用户确认收货", now);
        return actionResponse(orderMapper.selectById(orderId), userId, false);
    }

    public PageResult<Map<String, Object>> listMine(Long userId, String status, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.TradeOrder> mp = new Page<>(p, s);
        IPage<Entities.TradeOrder> result = orderMapper.selectPage(mp, Wrappers.<Entities.TradeOrder>lambdaQuery()
                .eq(Entities.TradeOrder::getUserId, userId)
                .eq(status != null && !status.isBlank(), Entities.TradeOrder::getStatus, status)
                .orderByDesc(Entities.TradeOrder::getCreatedAt).orderByDesc(Entities.TradeOrder::getId));
        Map<Long, List<Entities.OrderItem>> itemsMap = itemsByOrders(result.getRecords().stream().map(Entities.TradeOrder::getId).toList());
        Set<Long> reviewed = new HashSet<>();
        List<Long> allItemIds = itemsMap.values().stream().flatMap(List::stream).map(Entities.OrderItem::getId).toList();
        if (!allItemIds.isEmpty()) reviewed.addAll(reviewedItemIdsByIds(allItemIds));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.TradeOrder o : result.getRecords()) {
            List<Entities.OrderItem> ois = itemsMap.getOrDefault(o.getId(), List.of());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("orderNo", o.getOrderNo());
            m.put("status", o.getStatus());
            m.put("totalAmount", o.getTotalAmount());
            m.put("createdAt", o.getCreatedAt());
            m.put("itemCount", ois.stream().mapToInt(Entities.OrderItem::getQuantity).sum());
            List<Map<String, Object>> preview = new ArrayList<>();
            for (Entities.OrderItem oi : ois) {
                Map<String, Object> im = new LinkedHashMap<>();
                im.put("productId", oi.getProductId());
                im.put("productName", oi.getProductName());
                im.put("productImage", oi.getProductImage());
                im.put("quantity", oi.getQuantity());
                im.put("price", oi.getPrice());
                preview.add(im);
            }
            m.put("itemsPreview", preview);
            m.put("actions", userActions(o.getStatus(), ois, reviewed));
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public Map<String, Object> detailMine(Long userId, Long orderId) {
        Entities.TradeOrder order = requireOwn(userId, orderId);
        return detail(order, userActionsForOrder(order), null);
    }

    public PageResult<Map<String, Object>> adminList(String orderNo, String username, String status, String createdFrom, String createdTo,
                                                     Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        var qw = Wrappers.<Entities.TradeOrder>lambdaQuery()
                .like(orderNo != null && !orderNo.isBlank(), Entities.TradeOrder::getOrderNo, orderNo == null ? null : orderNo.trim())
                .eq(status != null && !status.isBlank(), Entities.TradeOrder::getStatus, status)
                .orderByDesc(Entities.TradeOrder::getCreatedAt).orderByDesc(Entities.TradeOrder::getId);
        if (username != null && !username.isBlank()) {
            List<Entities.User> users = userMapper.selectList(Wrappers.<Entities.User>lambdaQuery()
                    .like(Entities.User::getUsername, username.trim()));
            if (users.isEmpty()) return new PageResult<>(List.of(), 0, p, s);
            qw.in(Entities.TradeOrder::getUserId, users.stream().map(Entities.User::getId).toList());
        }
        try {
            if (createdFrom != null && !createdFrom.isBlank()) qw.ge(Entities.TradeOrder::getCreatedAt, LocalDate.parse(createdFrom.trim()).atStartOfDay());
            if (createdTo != null && !createdTo.isBlank()) qw.lt(Entities.TradeOrder::getCreatedAt, LocalDate.parse(createdTo.trim()).plusDays(1).atStartOfDay());
        } catch (Exception e) {
            throw BizException.validation("日期格式应为 yyyy-MM-dd");
        }
        if (createdFrom != null && !createdFrom.isBlank() && createdTo != null && !createdTo.isBlank()) {
            if (LocalDate.parse(createdFrom.trim()).isAfter(LocalDate.parse(createdTo.trim()))) throw BizException.validation("开始日期不能晚于结束日期");
        }
        Page<Entities.TradeOrder> mp = new Page<>(p, s);
        IPage<Entities.TradeOrder> result = orderMapper.selectPage(mp, qw);
        Map<Long, List<Entities.OrderItem>> itemsMap = itemsByOrders(result.getRecords().stream().map(Entities.TradeOrder::getId).toList());
        Map<Long, String> usernames = userNames();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.TradeOrder o : result.getRecords()) {
            List<Entities.OrderItem> ois = itemsMap.getOrDefault(o.getId(), List.of());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("orderNo", o.getOrderNo());
            m.put("userId", o.getUserId());
            m.put("username", usernames.get(o.getUserId()));
            m.put("status", o.getStatus());
            m.put("totalAmount", o.getTotalAmount());
            m.put("itemCount", ois.stream().mapToInt(Entities.OrderItem::getQuantity).sum());
            m.put("receiverName", o.getReceiverName());
            m.put("createdAt", o.getCreatedAt());
            m.put("paidAt", o.getPaidAt());
            m.put("shippedAt", o.getShippedAt());
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public Map<String, Object> adminDetail(Long orderId) {
        Entities.TradeOrder order = orderMapper.selectById(orderId);
        if (order == null) throw BizException.notFound("订单不存在");
        List<String> actions = switch (order.getStatus()) {
            case "PENDING_PAYMENT" -> List.of("CANCEL");
            case "PAID" -> List.of("SHIP", "CANCEL");
            default -> List.of();
        };
        Entities.User user = userMapper.selectById(order.getUserId());
        Map<String, Object> userMap = new LinkedHashMap<>();
        if (user != null) {
            userMap.put("id", user.getId());
            userMap.put("username", user.getUsername());
            userMap.put("nickname", user.getNickname());
        }
        return detail(order, actions, userMap);
    }

    private Map<String, Object> actionResponse(Entities.TradeOrder order, Long userId, boolean admin) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", order.getId());
        m.put("orderNo", order.getOrderNo());
        m.put("status", order.getStatus());
        m.put("paidAt", order.getPaidAt());
        m.put("completedAt", order.getCompletedAt());
        m.put("cancelledAt", order.getCancelledAt());
        m.put("actions", admin ? List.of() : userActionsForOrder(order));
        return m;
    }

    private Map<String, Object> adminSummary(Entities.TradeOrder order) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", order.getId());
        m.put("orderNo", order.getOrderNo());
        m.put("status", order.getStatus());
        m.put("totalAmount", order.getTotalAmount());
        m.put("shippedAt", order.getShippedAt());
        m.put("shippingCompany", order.getShippingCompany());
        m.put("trackingNo", order.getTrackingNo());
        m.put("cancelledAt", order.getCancelledAt());
        m.put("cancelReason", order.getCancelReason());
        m.put("actions", switch (order.getStatus()) {
            case "PENDING_PAYMENT" -> List.of("CANCEL");
            case "PAID" -> List.of("SHIP", "CANCEL");
            default -> List.of();
        });
        return m;
    }

    private List<String> userActionsForOrder(Entities.TradeOrder order) {
        return switch (order.getStatus()) {
            case "PENDING_PAYMENT" -> List.of("PAY", "CANCEL");
            case "PAID" -> List.of("CANCEL");
            case "SHIPPED" -> List.of("CONFIRM");
            case "COMPLETED" -> {
                List<Entities.OrderItem> items = items(order.getId());
                Set<Long> reviewed = reviewedItemIds(items);
                boolean anyUnreviewed = items.stream().anyMatch(i -> !reviewed.contains(i.getId()));
                yield anyUnreviewed ? List.of("REVIEW") : List.of();
            }
            default -> List.of();
        };
    }

    private List<String> userActions(String status, List<Entities.OrderItem> items, Set<Long> reviewed) {
        return switch (status) {
            case "PENDING_PAYMENT" -> List.of("PAY", "CANCEL");
            case "PAID" -> List.of("CANCEL");
            case "SHIPPED" -> List.of("CONFIRM");
            case "COMPLETED" -> items.stream().anyMatch(i -> !reviewed.contains(i.getId())) ? List.of("REVIEW") : List.of();
            default -> List.of();
        };
    }

    private Map<String, Object> detail(Entities.TradeOrder order, List<String> actions, Map<String, Object> userMap) {
        List<Entities.OrderItem> items = items(order.getId());
        Map<Long, Entities.Review> reviewByItem = new HashMap<>();
        if (!items.isEmpty()) {
            List<Entities.Review> reviews = reviewMapper.selectList(Wrappers.<Entities.Review>lambdaQuery()
                    .in(Entities.Review::getOrderItemId, items.stream().map(Entities.OrderItem::getId).toList()));
            reviews.forEach(r -> reviewByItem.put(r.getOrderItemId(), r));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        if (userMap != null) m.put("user", userMap);
        m.put("id", order.getId());
        m.put("orderNo", order.getOrderNo());
        m.put("userId", order.getUserId());
        m.put("status", order.getStatus());
        m.put("totalAmount", order.getTotalAmount());
        m.put("receiverName", order.getReceiverName());
        m.put("receiverPhone", order.getReceiverPhone());
        m.put("receiverAddress", order.getReceiverAddress());
        m.put("remark", order.getRemark());
        m.put("shippingCompany", order.getShippingCompany());
        m.put("trackingNo", order.getTrackingNo());
        m.put("cancelReason", order.getCancelReason());
        m.put("createdAt", order.getCreatedAt());
        m.put("expiresAt", order.getExpiresAt());
        m.put("paidAt", order.getPaidAt());
        m.put("shippedAt", order.getShippedAt());
        m.put("completedAt", order.getCompletedAt());
        m.put("cancelledAt", order.getCancelledAt());
        List<Map<String, Object>> itemList = new ArrayList<>();
        for (Entities.OrderItem oi : items) {
            Entities.Review r = reviewByItem.get(oi.getId());
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("id", oi.getId());
            im.put("productId", oi.getProductId());
            im.put("productName", oi.getProductName());
            im.put("productImage", oi.getProductImage());
            im.put("categoryId", oi.getCategoryId());
            im.put("price", oi.getPrice());
            im.put("quantity", oi.getQuantity());
            im.put("subtotal", oi.getSubtotal());
            im.put("reviewed", r != null);
            im.put("reviewId", r == null ? null : r.getId());
            itemList.add(im);
        }
        m.put("items", itemList);
        List<Entities.OrderStatusLog> logs = logMapper.selectList(Wrappers.<Entities.OrderStatusLog>lambdaQuery()
                .eq(Entities.OrderStatusLog::getOrderId, order.getId()).orderByAsc(Entities.OrderStatusLog::getId));
        List<Map<String, Object>> logList = new ArrayList<>();
        for (Entities.OrderStatusLog l : logs) {
            Map<String, Object> lm = new LinkedHashMap<>();
            lm.put("fromStatus", l.getFromStatus());
            lm.put("toStatus", l.getToStatus());
            lm.put("operatorType", l.getOperatorType());
            lm.put("remark", l.getRemark());
            lm.put("createdAt", l.getCreatedAt());
            logList.add(lm);
        }
        m.put("statusLogs", logList);
        m.put("actions", actions);
        return m;
    }

    private Entities.TradeOrder requireOwn(Long userId, Long orderId) {
        Entities.TradeOrder order = orderMapper.selectOne(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .eq(Entities.TradeOrder::getId, orderId).eq(Entities.TradeOrder::getUserId, userId));
        if (order == null) throw BizException.notFound("订单不存在");
        return order;
    }

    private List<Entities.OrderItem> items(Long orderId) {
        return orderItemMapper.selectList(Wrappers.<Entities.OrderItem>lambdaQuery()
                .eq(Entities.OrderItem::getOrderId, orderId).orderByAsc(Entities.OrderItem::getId));
    }

    private Map<Long, List<Entities.OrderItem>> itemsByOrders(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) return Map.of();
        List<Entities.OrderItem> all = orderItemMapper.selectList(Wrappers.<Entities.OrderItem>lambdaQuery()
                .in(Entities.OrderItem::getOrderId, orderIds).orderByAsc(Entities.OrderItem::getId));
        Map<Long, List<Entities.OrderItem>> map = new HashMap<>();
        for (Entities.OrderItem oi : all) map.computeIfAbsent(oi.getOrderId(), k -> new ArrayList<>()).add(oi);
        return map;
    }

    private Set<Long> reviewedItemIds(List<Entities.OrderItem> items) {
        if (items.isEmpty()) return Set.of();
        return reviewedItemIdsByIds(items.stream().map(Entities.OrderItem::getId).toList());
    }

    private Set<Long> reviewedItemIdsByIds(List<Long> itemIds) {
        if (itemIds.isEmpty()) return Set.of();
        Set<Long> ids = new HashSet<>();
        reviewMapper.selectList(Wrappers.<Entities.Review>lambdaQuery().in(Entities.Review::getOrderItemId, itemIds))
                .forEach(r -> ids.add(r.getOrderItemId()));
        return ids;
    }

    private Map<Long, String> userNames() {
        Map<Long, String> map = new HashMap<>();
        userMapper.selectList(null).forEach(u -> map.put(u.getId(), u.getUsername()));
        return map;
    }

    private void addLog(Long orderId, String from, String to, String operatorType, Long operatorId, String remark, LocalDateTime at) {
        Entities.OrderStatusLog log = new Entities.OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperatorType(operatorType);
        log.setOperatorId(operatorId);
        log.setRemark(remark == null ? null : (remark.length() > 200 ? remark.substring(0, 200) : remark));
        log.setCreatedAt(at);
        logMapper.insert(log);
    }
}
