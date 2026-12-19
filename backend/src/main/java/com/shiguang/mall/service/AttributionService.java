package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.OrderItemMapper;
import com.shiguang.mall.mapper.RecExposureMapper;
import com.shiguang.mall.mapper.TradeOrderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 曝光归因（内置调度任务，每 10 分钟）：已点击且 7 天内下单的曝光写入 ordered_at，条件更新保证幂等。
 */
@Service
public class AttributionService {
    private static final Logger log = LoggerFactory.getLogger(AttributionService.class);
    private final TradeOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final RecExposureMapper exposureMapper;

    public AttributionService(TradeOrderMapper orderMapper, OrderItemMapper orderItemMapper, RecExposureMapper exposureMapper) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.exposureMapper = exposureMapper;
    }

    @Scheduled(fixedDelay = 600_000, initialDelay = 90_000)
    public void scheduled() {
        try {
            int n = attribute();
            if (n > 0) log.info("曝光归因任务写入 ordered_at 曝光数={}", n);
        } catch (Exception e) {
            log.error("曝光归因任务失败", e);
        }
    }

    public int attribute() {
        int updated = 0;
        List<Entities.TradeOrder> orders = orderMapper.selectList(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .isNotNull(Entities.TradeOrder::getPaidAt).orderByAsc(Entities.TradeOrder::getPaidAt));
        for (Entities.TradeOrder order : orders) {
            LocalDateTime paidAt = order.getPaidAt();
            LocalDateTime earliestClick = paidAt.minusDays(7);
            List<Entities.OrderItem> items = orderItemMapper.selectList(Wrappers.<Entities.OrderItem>lambdaQuery()
                    .eq(Entities.OrderItem::getOrderId, order.getId()));
            for (Entities.OrderItem item : items) {
                List<Entities.RecExposure> exposures = exposureMapper.selectList(Wrappers.<Entities.RecExposure>lambdaQuery()
                        .eq(Entities.RecExposure::getUserId, order.getUserId())
                        .eq(Entities.RecExposure::getProductId, item.getProductId())
                        .isNotNull(Entities.RecExposure::getClickedAt)
                        .le(Entities.RecExposure::getClickedAt, paidAt)
                        .ge(Entities.RecExposure::getClickedAt, earliestClick)
                        .isNull(Entities.RecExposure::getOrderedAt)
                        .orderByDesc(Entities.RecExposure::getClickedAt).orderByDesc(Entities.RecExposure::getId)
                        .last("LIMIT 1"));
                if (!exposures.isEmpty()) {
                    Entities.RecExposure ex = exposures.get(0);
                    updated += exposureMapper.update(null, Wrappers.<Entities.RecExposure>lambdaUpdate()
                            .eq(Entities.RecExposure::getId, ex.getId())
                            .isNull(Entities.RecExposure::getOrderedAt)
                            .set(Entities.RecExposure::getOrderedAt, paidAt));
                }
            }
        }
        return updated;
    }
}
