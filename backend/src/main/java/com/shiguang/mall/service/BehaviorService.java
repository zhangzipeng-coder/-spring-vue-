package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.Ids;
import com.shiguang.mall.common.RateLimiterService;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class BehaviorService {
    private static final Logger log = LoggerFactory.getLogger(BehaviorService.class);
    private static final Set<String> CLIENT_TYPES = Set.of("CLICK", "VIEW", "SEARCH");
    private static final Pattern EVENT_ID = Pattern.compile("^[A-Za-z0-9._:-]{1,64}$");

    private final UserBehaviorMapper behaviorMapper;
    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final RecExposureMapper exposureMapper;
    private final RateLimiterService rateLimiterService;

    public BehaviorService(UserBehaviorMapper behaviorMapper, ProductMapper productMapper, ProductCategoryMapper categoryMapper,
                           RecExposureMapper exposureMapper, RateLimiterService rateLimiterService) {
        this.behaviorMapper = behaviorMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.exposureMapper = exposureMapper;
        this.rateLimiterService = rateLimiterService;
    }

    public Map<String, Object> batch(Long userId, Dtos.BehaviorBatchReq req) {
        String key = "behavior:" + userId;
        if (!rateLimiterService.tryAcquire(key, 60, Duration.ofMinutes(1))) {
            throw BizException.tooMany("RATE_LIMITED", "行为上报过于频繁，请稍后再试", rateLimiterService.retryAfterSeconds(key, Duration.ofMinutes(1)));
        }
        List<Dtos.BehaviorEventReq> events = req.events();
        if (events.size() > 50) throw BizException.validation("单次最多上报 50 条行为");
        int accepted = 0, duplicate = 0;
        List<Map<String, Object>> rejected = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < events.size(); i++) {
            Dtos.BehaviorEventReq e = events.get(i);
            String error = validateClientEvent(e);
            if (error != null) {
                rejected.add(reject(i, error));
                continue;
            }
            String type = e.type();
            LocalDateTime occurredAt = now;
            Entities.UserBehavior b = new Entities.UserBehavior();
            b.setUserId(userId);
            b.setEventId(e.eventId());
            b.setBehaviorType(type);
            if ("SEARCH".equals(type)) {
                b.setKeyword(e.keyword().trim());
                b.setScene(e.scene() == null || e.scene().isBlank() ? "SEARCH_RESULT" : e.scene().trim());
            } else {
                b.setProductId(e.productId());
                b.setScene(e.scene() == null || e.scene().isBlank() ? ("CLICK".equals(type) ? "PRODUCT_DETAIL" : "PRODUCT_DETAIL") : e.scene().trim());
                if ("CLICK".equals(type)) {
                    b.setRequestId(e.requestId() == null || e.requestId().isBlank() ? null : e.requestId().trim());
                    b.setPosition(e.position());
                }
                if ("VIEW".equals(type)) {
                    b.setDwellMs(Math.min(Math.max(e.dwellMs(), 0), 600000));
                }
            }
            b.setOccurredAt(occurredAt);
            try {
                behaviorMapper.insert(b);
                accepted++;
                if ("CLICK".equals(type) && b.getRequestId() != null) {
                    exposureMapper.update(null, Wrappers.<Entities.RecExposure>lambdaUpdate()
                            .eq(Entities.RecExposure::getRequestId, b.getRequestId())
                            .eq(Entities.RecExposure::getUserId, userId)
                            .eq(Entities.RecExposure::getProductId, b.getProductId())
                            .isNull(Entities.RecExposure::getClickedAt)
                            .set(Entities.RecExposure::getClickedAt, now));
                }
            } catch (org.springframework.dao.DuplicateKeyException dup) {
                duplicate++;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accepted", accepted);
        result.put("duplicate", duplicate);
        result.put("rejected", rejected);
        return result;
    }

    private Map<String, Object> reject(int index, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("index", index);
        m.put("reason", reason);
        return m;
    }

    private String validateClientEvent(Dtos.BehaviorEventReq e) {
        if (e == null) return "事件不能为空";
        if (e.eventId() == null || !EVENT_ID.matcher(e.eventId()).matches()) return "eventId 不合法";
        if (e.type() == null || !CLIENT_TYPES.contains(e.type())) return "行为类型不允许由客户端上报";
        if (e.scene() != null && e.scene().length() > 30) return "scene 过长";
        if (e.requestId() != null && e.requestId().length() > 64) return "requestId 过长";
        if ("SEARCH".equals(e.type())) {
            if (e.productId() != null) return "搜索行为不能携带商品";
            if (e.keyword() == null) return "搜索关键词不能为空";
            String kw = e.keyword().trim();
            if (kw.isEmpty() || kw.length() > 50) return "搜索关键词长度需为 1-50 字";
            return null;
        }
        if (e.productId() == null) return "商品不能为空";
        Entities.Product p = productMapper.selectById(e.productId());
        if (p == null || p.getDeletedAt() != null || !"ON_SALE".equals(p.getStatus())) return "商品不存在或已下架";
        Entities.ProductCategory c = categoryMapper.selectById(p.getCategoryId());
        Entities.ProductCategory pc = c == null ? null : categoryMapper.selectById(c.getParentId());
        if (c == null || c.getDeletedAt() != null || !"ENABLED".equals(c.getStatus())
                || pc == null || pc.getDeletedAt() != null || !"ENABLED".equals(pc.getStatus())) return "商品不存在或已下架";
        if ("CLICK".equals(e.type())) {
            if (e.position() != null && e.position() < 1) return "position 不合法";
            return null;
        }
        if ("VIEW".equals(e.type())) {
            if (e.dwellMs() == null || e.dwellMs() < 0) return "VIEW 行为需携带合法的 dwellMs";
            return null;
        }
        return null;
    }

    /** 业务事务提交后异步写入服务端行为；失败只记录日志，不影响主业务。 */
    public void recordAfterCommit(Long userId, String type, Long productId, String scene, String requestId, Integer position, Integer dwellMs) {
        Runnable task = () -> recordServerSafe(userId, type, productId, scene, requestId, position, dwellMs);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    public void recordServerSafe(Long userId, String type, Long productId, String scene, String requestId, Integer position, Integer dwellMs) {
        try {
            recordServer(userId, type, productId, scene, requestId, position, dwellMs, null);
        } catch (Exception e) {
            log.error("写入服务端行为失败 userId={} type={} productId={}", userId, type, productId, e);
        }
    }

    /** 服务端受控写入（FAVORITE/CART/PURCHASE/REVIEW/DISLIKE），不接受客户端直接调用。 */
    public void recordServer(Long userId, String type, Long productId, String scene, String requestId, Integer position, Integer dwellMs, LocalDateTime fixedTime) {
        Entities.UserBehavior b = new Entities.UserBehavior();
        b.setUserId(userId);
        b.setEventId(Ids.uuid32());
        b.setBehaviorType(type);
        b.setProductId(productId);
        b.setScene(scene);
        b.setRequestId(requestId);
        b.setPosition(position);
        b.setDwellMs(dwellMs);
        b.setOccurredAt(fixedTime == null ? LocalDateTime.now() : fixedTime);
        behaviorMapper.insert(b);
    }
}
