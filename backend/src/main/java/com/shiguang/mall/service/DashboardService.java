package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.common.DateUtils;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
public class DashboardService {
    private static final List<String> ORDER_STATUSES = List.of("PENDING_PAYMENT", "PAID", "SHIPPED", "COMPLETED", "CANCELLED");

    private final TradeOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductCategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final RecommendService recommendService;
    private final AiSessionService aiSessionService;

    public DashboardService(TradeOrderMapper orderMapper, OrderItemMapper orderItemMapper, ProductCategoryMapper categoryMapper,
                            UserMapper userMapper, RecommendService recommendService, AiSessionService aiSessionService) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.categoryMapper = categoryMapper;
        this.userMapper = userMapper;
        this.recommendService = recommendService;
        this.aiSessionService = aiSessionService;
    }

    public Map<String, Object> overview(String from, String to) {
        DateUtils.DateRange range = DateUtils.range(from, to);
        long userTotal = count(userMapper.selectCount(Wrappers.<Entities.User>lambdaQuery().eq(Entities.User::getRole, "USER")));
        long newUsers = count(userMapper.selectCount(Wrappers.<Entities.User>lambdaQuery().eq(Entities.User::getRole, "USER")
                .ge(Entities.User::getCreatedAt, range.start()).lt(Entities.User::getCreatedAt, range.endExclusive())));

        List<Entities.TradeOrder> paidOrders = orderMapper.selectList(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .in(Entities.TradeOrder::getStatus, List.of("PAID", "SHIPPED", "COMPLETED"))
                .isNotNull(Entities.TradeOrder::getPaidAt)
                .ge(Entities.TradeOrder::getPaidAt, range.start()).lt(Entities.TradeOrder::getPaidAt, range.endExclusive()));
        long paidOrderCount = paidOrders.size();
        BigDecimal salesAmount = BigDecimal.ZERO;
        Map<String, long[]> dayAgg = new HashMap<>();
        Map<String, BigDecimal> daySales = new HashMap<>();
        List<Long> orderIds = new ArrayList<>();
        for (Entities.TradeOrder o : paidOrders) {
            orderIds.add(o.getId());
            salesAmount = salesAmount.add(o.getTotalAmount());
            String d = o.getPaidAt().toLocalDate().toString();
            dayAgg.computeIfAbsent(d, k -> new long[1])[0]++;
            daySales.merge(d, o.getTotalAmount(), BigDecimal::add);
        }
        salesAmount = salesAmount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgOrderAmount = paidOrderCount == 0 ? BigDecimal.ZERO.setScale(2)
                : salesAmount.divide(BigDecimal.valueOf(paidOrderCount), 2, RoundingMode.HALF_UP);

        List<Map<String, Object>> salesTrend = new ArrayList<>();
        for (LocalDate d = range.from(); !d.isAfter(range.to()); d = d.plusDays(1)) {
            String key = d.toString();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", key);
            m.put("paidOrderCount", dayAgg.getOrDefault(key, new long[1])[0]);
            m.put("salesAmount", daySales.getOrDefault(key, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
            salesTrend.add(m);
        }

        List<Entities.TradeOrder> createdOrders = orderMapper.selectList(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .ge(Entities.TradeOrder::getCreatedAt, range.start()).lt(Entities.TradeOrder::getCreatedAt, range.endExclusive()));
        Map<String, Long> statusCount = new HashMap<>();
        for (Entities.TradeOrder o : createdOrders) statusCount.merge(o.getStatus(), 1L, Long::sum);
        List<Map<String, Object>> orderStatusDistribution = new ArrayList<>();
        for (String st : ORDER_STATUSES) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("status", st);
            m.put("count", statusCount.getOrDefault(st, 0L));
            orderStatusDistribution.add(m);
        }

        Map<Long, String> catNames = new HashMap<>();
        for (Entities.ProductCategory c : categoryMapper.selectList(null)) catNames.put(c.getId(), c.getName());
        Map<Long, long[]> catQty = new HashMap<>();
        Map<Long, BigDecimal> catAmount = new HashMap<>();
        Map<Long, String> productNames = new HashMap<>();
        Map<Long, long[]> prodQty = new HashMap<>();
        Map<Long, BigDecimal> prodAmount = new HashMap<>();
        if (!orderIds.isEmpty()) {
            List<Entities.OrderItem> items = orderItemMapper.selectList(Wrappers.<Entities.OrderItem>lambdaQuery().in(Entities.OrderItem::getOrderId, orderIds));
            for (Entities.OrderItem it : items) {
                catQty.computeIfAbsent(it.getCategoryId(), k -> new long[1])[0] += it.getQuantity();
                catAmount.merge(it.getCategoryId(), it.getSubtotal(), BigDecimal::add);
                productNames.put(it.getProductId(), it.getProductName());
                prodQty.computeIfAbsent(it.getProductId(), k -> new long[1])[0] += it.getQuantity();
                prodAmount.merge(it.getProductId(), it.getSubtotal(), BigDecimal::add);
            }
        }
        List<Map<String, Object>> topCategories = new ArrayList<>();
        List<Long> catIds = new ArrayList<>(catAmount.keySet());
        catIds.sort((a, b) -> {
            int c = catAmount.get(b).compareTo(catAmount.get(a));
            return c != 0 ? c : Long.compare(a, b);
        });
        for (int i = 0; i < Math.min(5, catIds.size()); i++) {
            Long cid = catIds.get(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("categoryId", cid);
            m.put("categoryName", catNames.getOrDefault(cid, "未知分类"));
            m.put("salesAmount", catAmount.get(cid).setScale(2, RoundingMode.HALF_UP));
            m.put("quantity", catQty.getOrDefault(cid, new long[1])[0]);
            topCategories.add(m);
        }
        List<Map<String, Object>> topProducts = new ArrayList<>();
        List<Long> pids = new ArrayList<>(prodQty.keySet());
        pids.sort((a, b) -> {
            int c = Long.compare(prodQty.get(b)[0], prodQty.get(a)[0]);
            if (c != 0) return c;
            int s = prodAmount.get(b).compareTo(prodAmount.get(a));
            return s != 0 ? s : Long.compare(a, b);
        });
        for (int i = 0; i < Math.min(5, pids.size()); i++) {
            Long pid = pids.get(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("productId", pid);
            m.put("productName", productNames.get(pid));
            m.put("salesAmount", prodAmount.get(pid).setScale(2, RoundingMode.HALF_UP));
            m.put("quantity", prodQty.get(pid)[0]);
            topProducts.add(m);
        }

        Map<String, Object> recSummary = recommendService.dashboard(from, to).get("overview") instanceof Map<?, ?> mm
                ? castMap(mm) : Map.of();
        Map<String, Object> aiSummary = aiSessionService.dashboard(from, to).get("overview") instanceof Map<?, ?> am
                ? castMap(am) : Map.of();

        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("userTotal", userTotal);
        cards.put("newUsers", newUsers);
        cards.put("paidOrderCount", paidOrderCount);
        cards.put("salesAmount", salesAmount);
        cards.put("avgOrderAmount", avgOrderAmount);
        cards.put("recCtr", recSummary.get("ctr"));
        cards.put("attributedOrders", recSummary.getOrDefault("attributedOrders", 0L));
        cards.put("aiAnswers", aiSummary.getOrDefault("answerCount", 0L));
        cards.put("aiDownCount", aiSummary.getOrDefault("downCount", 0L));
        cards.put("aiTickets", aiSummary.getOrDefault("ticketCount", 0L));

        Map<String, Object> rangeMap = new LinkedHashMap<>();
        rangeMap.put("from", range.from().toString());
        rangeMap.put("to", range.to().toString());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("range", rangeMap);
        result.put("cards", cards);
        result.put("salesTrend", salesTrend);
        result.put("orderStatusDistribution", orderStatusDistribution);
        result.put("topCategories", topCategories);
        result.put("topProducts", topProducts);
        result.put("recSummary", recSummary);
        result.put("aiSummary", aiSummary);
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Map<?, ?> m) {
        return (Map<String, Object>) m;
    }

    private long count(Long v) {
        return v == null ? 0 : v;
    }
}
