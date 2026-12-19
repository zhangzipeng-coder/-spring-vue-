package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shiguang.mall.ai.PiiMasker;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import com.shiguang.mall.recommend.RecModels.HardFilter;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * AI 白名单工具（6 个）：真实执行业务查询/草稿，所有用户身份取 JWT，不信任模型传入的 userId。
 */
@Service
public class AiToolService {
    private static final Set<String> CATEGORIES = Set.of("PRODUCT", "ORDER", "ACCOUNT", "COMPLAINT", "OTHER");
    private static final Set<String> ORDER_STATUS = Set.of("PENDING_PAYMENT", "PAID", "SHIPPED", "COMPLETED", "CANCELLED");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ProductService productService;
    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final RecommendService recommendService;
    private final TradeOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper logMapper;

    public AiToolService(ProductService productService, ProductMapper productMapper, ProductCategoryMapper categoryMapper,
                         RecommendService recommendService, TradeOrderMapper orderMapper, OrderItemMapper orderItemMapper,
                         OrderStatusLogMapper logMapper) {
        this.productService = productService;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.recommendService = recommendService;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.logMapper = logMapper;
    }

    public static final List<String> TOOL_NAMES = List.of("searchProducts", "getProductDetail", "recommendProducts",
            "getMyOrders", "getMyOrderDetail", "prepareTicketDraft");

    public static String runningLabel(String name) {
        return switch (name) {
            case "searchProducts" -> "正在查询商品信息";
            case "getProductDetail" -> "正在查询商品实时库存";
            case "recommendProducts" -> "正在筛选适合的商品";
            case "getMyOrders" -> "正在查询你的订单";
            case "getMyOrderDetail" -> "正在查询订单详情";
            case "prepareTicketDraft" -> "正在整理工单草稿";
            default -> "正在处理";
        };
    }

    public static String doneLabel(String name) {
        return switch (name) {
            case "searchProducts" -> "商品信息查询完成";
            case "getProductDetail" -> "商品信息查询完成";
            case "recommendProducts" -> "商品筛选完成";
            case "getMyOrders" -> "订单查询完成";
            case "getMyOrderDetail" -> "订单详情查询完成";
            case "prepareTicketDraft" -> "工单草稿已生成";
            default -> "处理完成";
        };
    }

    public static List<Map<String, Object>> toolDefinitions() {
        List<Map<String, Object>> tools = new ArrayList<>();
        Map<String, Object> search = new LinkedHashMap<>();
        search.put("query", prop("string", "关键词，最多 50 字", 50, null));
        search.put("categoryId", prop("integer", "二级或一级分类 ID", null, null));
        search.put("minPrice", prop("number", "最低预算（元）", null, null));
        search.put("maxPrice", prop("number", "最高预算（元）", null, null));
        search.put("size", prop("integer", "返回数量，默认 5", null, 10));
        tools.add(fn("searchProducts", "按关键词、类目、预算搜索在售商品，返回实时价格与库存；用户只给出商品名称或询问是否有货时优先使用本工具。", schema(search, null)));

        tools.add(fn("getProductDetail", "通过商品 ID 查询单个商品实时详情（价格、库存、状态、属性、描述）；不掌握确切 productId 时请改用 searchProducts 按名称搜索。",
                schema(Map.of("productId", prop("integer", "商品 ID", null, null)), "productId")));

        tools.add(fn("recommendProducts", "按类目、预算区间、标签与用户偏好筛选推荐商品，返回带推荐理由的商品卡片；tags 仅传用户明确提到或常见的具体商品属性词（如 降噪、便携、保温杯），不要臆造抽象标签，没有把握时不传该参数。",
                schema(recommendProps(), null)));

        Map<String, Object> orders = new LinkedHashMap<>();
        orders.put("status", prop("string", "订单状态：PENDING_PAYMENT/PAID/SHIPPED/COMPLETED/CANCELLED", null, null));
        orders.put("limit", prop("integer", "返回数量，默认 5", null, 10));
        tools.add(fn("getMyOrders", "查询当前用户最近订单列表（仅本人，无需用户提供订单号），返回最少必要字段。", schema(orders, null)));

        tools.add(fn("getMyOrderDetail", "查询当前用户某笔订单的详情、物流与状态时间线（仅本人）。",
                schema(Map.of("orderNo", prop("string", "订单号", 32, null)), "orderNo")));

        Map<String, Object> ticket = new LinkedHashMap<>();
        ticket.put("category", prop("string", "PRODUCT/ORDER/ACCOUNT/COMPLAINT/OTHER", null, null));
        ticket.put("subject", prop("string", "主题 2-100 字", 100, null));
        ticket.put("description", prop("string", "问题描述 5-500 字", 500, null));
        tools.add(fn("prepareTicketDraft", "生成人工工单草稿供用户确认后提交（不会直接创建工单）。",
                schema(ticket, "category", "subject", "description")));
        return tools;
    }

    private static Map<String, Object> prop(String type, String desc, Integer maxLength, Integer max) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("type", type);
        if (desc != null) p.put("description", desc);
        if (maxLength != null) p.put("maxLength", maxLength);
        if (max != null) { p.put("minimum", 1); p.put("maximum", max); }
        return p;
    }

    private static Map<String, Object> fn(String name, String desc, Map<String, Object> params) {
        Map<String, Object> function = new LinkedHashMap<>();
        function.put("name", name);
        function.put("description", desc);
        function.put("parameters", params);
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        tool.put("function", function);
        return tool;
    }

    private static Map<String, Object> schema(Map<String, Object> props, String... required) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("type", "object");
        s.put("properties", props);
        if (required != null && required.length > 0) s.put("required", List.of(required));
        s.put("additionalProperties", false);
        return s;
    }

    private static Map<String, Object> recommendProps() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("categoryId", Map.of("type", "integer", "description", "分类 ID；不确定时不要传，可改用关键词或预算筛选"));
        p.put("minPrice", Map.of("type", "number", "description", "最低预算（元）"));
        p.put("maxPrice", Map.of("type", "number", "description", "最高预算（元）"));
        Map<String, Object> tags = new LinkedHashMap<>();
        tags.put("type", "array");
        tags.put("items", Map.of("type", "string"));
        tags.put("maxItems", 5);
        tags.put("description", "具体商品标签过滤（命中任意一个即可）；没有明确具体的属性词时不要传该参数");
        p.put("tags", tags);
        Map<String, Object> size = new LinkedHashMap<>();
        size.put("type", "integer");
        size.put("minimum", 1);
        size.put("maximum", 5);
        size.put("description", "返回数量，默认 3");
        p.put("size", size);
        p.put("excludePurchased", Map.of("type", "boolean", "description", "是否排除已购，默认 true"));
        return p;
    }

    public record ToolExecution(boolean success, String resultJson, Map<String, Object> payload,
                                List<Map<String, Object>> productEvent, Map<String, Object> ticketDraft, String errorCode) {}

    private static class ArgException extends RuntimeException {
        ArgException(String message) { super(message); }
    }

    public ToolExecution execute(Long userId, String name, String argsJson) {
        if (name == null || !TOOL_NAMES.contains(name)) {
            return error("TOOL_NOT_ALLOWED", "该工具不可用", "TOOL_NOT_ALLOWED");
        }
        try {
            JsonNode args = (argsJson == null || argsJson.isBlank()) ? MAPPER.createObjectNode() : MAPPER.readTree(argsJson);
            if (args == null || !args.isObject()) throw new ArgException("参数必须为 JSON 对象");
            ToolExecution exec = switch (name) {
                case "searchProducts" -> searchProducts(args);
                case "getProductDetail" -> getProductDetail(args);
                case "recommendProducts" -> recommendProducts(userId, args);
                case "getMyOrders" -> getMyOrders(userId, args);
                case "getMyOrderDetail" -> getMyOrderDetail(userId, args);
                case "prepareTicketDraft" -> prepareTicketDraft(args);
                default -> error("TOOL_NOT_ALLOWED", "该工具不可用", "TOOL_NOT_ALLOWED");
            };
            if (exec.resultJson() != null && exec.resultJson().length() > 4000) {
                String truncated = "{\"truncated\":true,\"data\":" + JsonUtils.toJson(PiiMasker.truncate(exec.resultJson(), 3800)) + "}";
                return new ToolExecution(exec.success(), truncated, exec.payload(), exec.productEvent(), exec.ticketDraft(), exec.errorCode());
            }
            return exec;
        } catch (ArgException e) {
            return error("INVALID_ARGS", e.getMessage(), "INVALID_ARGS");
        } catch (Exception e) {
            return error("TOOL_FAILED", "工具暂不可用", "TOOL_FAILED");
        }
    }

    private ToolExecution error(String code, String message, String errorCode) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("error", code);
        m.put("message", message);
        return new ToolExecution(false, JsonUtils.toJson(m), m, null, null, errorCode);
    }

    private void checkKeys(JsonNode args, String... allowed) {
        Set<String> allow = Set.of(allowed);
        Iterator<String> it = args.fieldNames();
        while (it.hasNext()) {
            String f = it.next();
            if (!allow.contains(f)) throw new ArgException("不支持的参数：" + f);
        }
    }

    private ToolExecution searchProducts(JsonNode args) {
        checkKeys(args, "query", "categoryId", "minPrice", "maxPrice", "size");
        String query = optText(args, "query", 50);
        Long rawCategoryId = optPositiveLong(args, "categoryId");
        Long categoryId = validCategoryId(rawCategoryId);
        BigDecimal min = optNonNegDecimal(args, "minPrice");
        BigDecimal max = optNonNegDecimal(args, "maxPrice");
        if (min != null && max != null && min.compareTo(max) > 0) throw new ArgException("minPrice 不能大于 maxPrice");
        int size = optInt(args, "size", 1, 10, 5);
        PageResult<Map<String, Object>> page = productService.publicSearch(query, categoryId, min, max, "default", 1, size);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> row : page.list()) {
            long pid = ((Number) row.get("id")).longValue();
            Entities.Product p = productMapper.selectById(pid);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", pid);
            item.put("name", row.get("name"));
            item.put("price", row.get("price"));
            item.put("stock", row.get("stock"));
            item.put("categoryId", row.get("categoryId"));
            item.put("tags", p == null ? List.of() : JsonUtils.parseList(p.getTags(), String.class));
            items.add(item);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("items", items);
        payload.put("total", page.total());
        return success(payload);
    }

    private ToolExecution getProductDetail(JsonNode args) {
        checkKeys(args, "productId");
        Long productId = reqPositiveLong(args, "productId");
        Entities.Product p = productMapper.selectById(productId);
        if (p == null || p.getDeletedAt() != null) return error("NOT_FOUND", "商品不存在", "NOT_FOUND");
        Entities.ProductCategory cat = categoryMapper.selectById(p.getCategoryId());
        Entities.ProductCategory parent = cat == null ? null : categoryMapper.selectById(cat.getParentId());
        boolean enabled = cat != null && cat.getDeletedAt() == null && "ENABLED".equals(cat.getStatus())
                && parent != null && parent.getDeletedAt() == null && "ENABLED".equals(parent.getStatus());
        if (!"ON_SALE".equals(p.getStatus()) || !enabled) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("productId", p.getId());
            payload.put("name", p.getName());
            payload.put("status", enabled ? p.getStatus() : "OFF_SHELF");
            payload.put("message", "该商品当前不可购买，已下架或暂未上架");
            return success(payload);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("productId", p.getId());
        payload.put("name", p.getName());
        payload.put("brand", p.getBrand());
        payload.put("categoryId", p.getCategoryId());
        payload.put("categoryName", cat.getName());
        payload.put("price", p.getPrice());
        payload.put("originalPrice", p.getOriginalPrice());
        payload.put("stock", p.getStock());
        payload.put("status", p.getStatus());
        payload.put("tags", JsonUtils.parseList(p.getTags(), String.class));
        try {
            payload.put("attributes", p.getAttributes() == null ? List.of() : MAPPER.readValue(p.getAttributes(), List.class));
        } catch (Exception e) {
            payload.put("attributes", List.of());
        }
        payload.put("description", PiiMasker.truncate(p.getDescription() == null ? "" : p.getDescription(), 800));
        payload.put("ratingAvg", p.getRatingAvg());
        payload.put("reviewCount", p.getReviewCount());
        return success(payload);
    }

    private ToolExecution recommendProducts(Long userId, JsonNode args) {
        checkKeys(args, "categoryId", "minPrice", "maxPrice", "tags", "size", "excludePurchased");
        Long rawCategoryId = optPositiveLong(args, "categoryId");
        Long categoryId = validCategoryId(rawCategoryId);
        Double min = optNonNegDouble(args, "minPrice");
        Double max = optNonNegDouble(args, "maxPrice");
        if (min != null && max != null && min > max) throw new ArgException("minPrice 不能大于 maxPrice");
        Set<String> requestedTags = new LinkedHashSet<>();
        if (args.has("tags") && !args.get("tags").isNull()) {
            JsonNode arr = args.get("tags");
            if (!arr.isArray()) throw new ArgException("tags 必须为字符串数组");
            if (arr.size() > 5) throw new ArgException("tags 最多 5 个");
            for (JsonNode t : arr) {
                if (!t.isTextual() || t.asText().isBlank() || t.asText().length() > 20) throw new ArgException("标签长度需为 1-20 字");
                requestedTags.add(t.asText().trim());
            }
        }
        // 模型可能臆造不存在的分类 ID 或抽象标签：忽略无法命中的过滤条件，避免把有效商品全部过滤掉
        List<String> droppedTags = new ArrayList<>();
        Set<String> tags = existingTagsOnly(requestedTags, droppedTags);
        int size = optInt(args, "size", 1, 5, 3);
        boolean excludePurchased = true;
        if (args.has("excludePurchased") && !args.get("excludePurchased").isNull()) {
            if (!args.get("excludePurchased").isBoolean()) throw new ArgException("excludePurchased 必须为布尔值");
            excludePurchased = args.get("excludePurchased").asBoolean();
        }
        Map<String, Object> rec = recommendService.recommendForAi(userId, new HardFilter(categoryId, min, max, tags.isEmpty() ? null : tags), size, excludePurchased);
        String requestId = (String) rec.get("requestId");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> recItems = (List<Map<String, Object>>) rec.get("items");
        List<Map<String, Object>> modelItems = new ArrayList<>();
        List<Map<String, Object>> eventItems = new ArrayList<>();
        for (Map<String, Object> r : recItems) {
            Map<String, Object> mi = new LinkedHashMap<>();
            mi.put("productId", r.get("productId"));
            mi.put("name", r.get("name"));
            mi.put("price", r.get("price"));
            mi.put("stock", r.get("stock"));
            mi.put("categoryId", r.get("categoryId"));
            mi.put("tags", r.get("tags"));
            mi.put("reasonCode", r.get("reasonCode"));
            mi.put("reasonText", r.get("reasonText"));
            modelItems.add(mi);
            Map<String, Object> ei = new LinkedHashMap<>();
            ei.put("productId", r.get("productId"));
            ei.put("name", r.get("name"));
            ei.put("price", r.get("price"));
            ei.put("image", r.get("image"));
            ei.put("reasonCode", r.get("reasonCode"));
            ei.put("reasonText", r.get("reasonText"));
            ei.put("requestId", requestId);
            eventItems.add(ei);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("requestId", requestId);
        payload.put("items", modelItems);
        if (rawCategoryId != null && categoryId == null) payload.put("ignoredCategoryId", rawCategoryId);
        if (!droppedTags.isEmpty()) payload.put("ignoredTags", droppedTags);
        return new ToolExecution(true, JsonUtils.toJson(payload), payload, eventItems, null, null);
    }

    private Long validCategoryId(Long categoryId) {
        if (categoryId == null) return null;
        Entities.ProductCategory c = categoryMapper.selectById(categoryId);
        if (c == null || c.getDeletedAt() != null || !"ENABLED".equals(c.getStatus())) return null;
        return categoryId;
    }

    /** 只保留在售商品标签中真实存在的标签（忽略大小写），不存在或为抽象词的标签记入 dropped。 */
    private Set<String> existingTagsOnly(Set<String> requested, List<String> dropped) {
        if (requested == null || requested.isEmpty()) return Set.of();
        List<Entities.Product> products = productMapper.selectList(Wrappers.<Entities.Product>lambdaQuery()
                .eq(Entities.Product::getStatus, "ON_SALE").isNull(Entities.Product::getDeletedAt));
        Set<String> existing = new HashSet<>();
        for (Entities.Product p : products) {
            List<String> list = JsonUtils.parseList(p.getTags(), String.class);
            if (list == null) continue;
            for (String t : list) {
                if (t != null && !t.isBlank()) existing.add(t.trim().toLowerCase());
            }
        }
        Set<String> kept = new LinkedHashSet<>();
        for (String t : requested) {
            if (existing.contains(t.trim().toLowerCase())) kept.add(t.trim());
            else dropped.add(t);
        }
        return kept;
    }

    private ToolExecution getMyOrders(Long userId, JsonNode args) {
        checkKeys(args, "status", "limit");
        String status = optText(args, "status", 20);
        if (status != null && !ORDER_STATUS.contains(status)) throw new ArgException("status 不合法");
        int limit = optInt(args, "limit", 1, 10, 5);
        var qw = Wrappers.<Entities.TradeOrder>lambdaQuery().eq(Entities.TradeOrder::getUserId, userId)
                .eq(status != null, Entities.TradeOrder::getStatus, status)
                .orderByDesc(Entities.TradeOrder::getCreatedAt).orderByDesc(Entities.TradeOrder::getId).last("LIMIT " + limit);
        List<Map<String, Object>> orders = new ArrayList<>();
        for (Entities.TradeOrder o : orderMapper.selectList(qw)) {
            Map<String, Object> om = new LinkedHashMap<>();
            om.put("orderNo", o.getOrderNo());
            om.put("status", o.getStatus());
            om.put("totalAmount", o.getTotalAmount());
            om.put("createdAt", o.getCreatedAt());
            List<Map<String, Object>> items = new ArrayList<>();
            for (Entities.OrderItem oi : orderItemMapper.selectList(Wrappers.<Entities.OrderItem>lambdaQuery().eq(Entities.OrderItem::getOrderId, o.getId()))) {
                Map<String, Object> im = new LinkedHashMap<>();
                im.put("name", oi.getProductName());
                im.put("quantity", oi.getQuantity());
                items.add(im);
            }
            om.put("items", items);
            orders.add(om);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orders", orders);
        return success(payload);
    }

    private ToolExecution getMyOrderDetail(Long userId, JsonNode args) {
        checkKeys(args, "orderNo");
        String orderNo = reqText(args, "orderNo", 32);
        Entities.TradeOrder o = orderMapper.selectOne(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .eq(Entities.TradeOrder::getOrderNo, orderNo).eq(Entities.TradeOrder::getUserId, userId));
        if (o == null) return error("NOT_FOUND_OR_FORBIDDEN", "订单不存在或无权查看", "NOT_FOUND_OR_FORBIDDEN");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderNo", o.getOrderNo());
        payload.put("status", o.getStatus());
        payload.put("totalAmount", o.getTotalAmount());
        payload.put("createdAt", o.getCreatedAt());
        payload.put("paidAt", o.getPaidAt());
        payload.put("shippedAt", o.getShippedAt());
        payload.put("completedAt", o.getCompletedAt());
        payload.put("cancelledAt", o.getCancelledAt());
        List<Map<String, Object>> items = new ArrayList<>();
        for (Entities.OrderItem oi : orderItemMapper.selectList(Wrappers.<Entities.OrderItem>lambdaQuery().eq(Entities.OrderItem::getOrderId, o.getId()))) {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("name", oi.getProductName());
            im.put("quantity", oi.getQuantity());
            im.put("price", oi.getPrice());
            items.add(im);
        }
        payload.put("items", items);
        payload.put("shippingCompany", o.getShippingCompany());
        payload.put("trackingNo", o.getTrackingNo());
        List<Map<String, Object>> logs = new ArrayList<>();
        for (Entities.OrderStatusLog l : logMapper.selectList(Wrappers.<Entities.OrderStatusLog>lambdaQuery()
                .eq(Entities.OrderStatusLog::getOrderId, o.getId()).orderByAsc(Entities.OrderStatusLog::getId))) {
            Map<String, Object> lm = new LinkedHashMap<>();
            lm.put("toStatus", l.getToStatus());
            lm.put("remark", l.getRemark());
            lm.put("createdAt", l.getCreatedAt());
            logs.add(lm);
        }
        payload.put("statusLogs", logs);
        Map<String, Object> receiver = new LinkedHashMap<>();
        receiver.put("name", PiiMasker.maskReceiverName(o.getReceiverName()));
        receiver.put("phone", PiiMasker.maskPhone(o.getReceiverPhone()));
        payload.put("receiver", receiver);
        return success(payload);
    }

    private ToolExecution prepareTicketDraft(JsonNode args) {
        checkKeys(args, "category", "subject", "description");
        String category = reqText(args, "category", 16);
        if (!CATEGORIES.contains(category)) throw new ArgException("category 不合法");
        String subject = reqText(args, "subject", 100);
        if (subject.length() < 2) throw new ArgException("subject 长度需为 2-100 字");
        String description = reqText(args, "description", 5000);
        if (description.length() < 5) throw new ArgException("description 长度需为 5-500 字");
        if (description.length() > 500) description = description.substring(0, 500);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("draft", true);
        payload.put("category", category);
        payload.put("subject", subject);
        payload.put("description", description);
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("category", category);
        draft.put("subject", subject);
        draft.put("description", description);
        return new ToolExecution(true, JsonUtils.toJson(payload), payload, null, draft, null);
    }

    private ToolExecution success(Map<String, Object> payload) {
        return new ToolExecution(true, JsonUtils.toJson(payload), payload, null, null, null);
    }

    private String optText(JsonNode args, String field, int max) {
        if (!args.has(field) || args.get(field).isNull()) return null;
        JsonNode n = args.get(field);
        if (!n.isTextual()) throw new ArgException(field + " 必须为字符串");
        String s = n.asText().trim();
        if (s.length() > max) throw new ArgException(field + " 长度不能超过 " + max);
        return s.isEmpty() ? null : s;
    }

    private String reqText(JsonNode args, String field, int max) {
        String s = optText(args, field, max);
        if (s == null) throw new ArgException(field + " 不能为空");
        return s;
    }

    private Long optPositiveLong(JsonNode args, String field) {
        if (!args.has(field) || args.get(field).isNull()) return null;
        JsonNode n = args.get(field);
        if (!n.isIntegralNumber() || n.asLong() <= 0) throw new ArgException(field + " 必须为正整数");
        return n.asLong();
    }

    private Long reqPositiveLong(JsonNode args, String field) {
        Long v = optPositiveLong(args, field);
        if (v == null) throw new ArgException(field + " 不能为空");
        return v;
    }

    private int optInt(JsonNode args, String field, int min, int max, int def) {
        if (!args.has(field) || args.get(field).isNull()) return def;
        JsonNode n = args.get(field);
        if (!n.isIntegralNumber()) throw new ArgException(field + " 必须为整数");
        int v = n.asInt();
        if (v < min || v > max) throw new ArgException(field + " 必须位于 [" + min + ", " + max + "]");
        return v;
    }

    private BigDecimal optNonNegDecimal(JsonNode args, String field) {
        Double d = optNonNegDouble(args, field);
        return d == null ? null : BigDecimal.valueOf(d);
    }

    private Double optNonNegDouble(JsonNode args, String field) {
        if (!args.has(field) || args.get(field).isNull()) return null;
        JsonNode n = args.get(field);
        if (!n.isNumber() || n.asDouble() < 0) throw new ArgException(field + " 必须为非负数字");
        return n.asDouble();
    }
}
