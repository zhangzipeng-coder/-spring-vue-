package com.shiguang.mall.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderTimeoutScheduler {
    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutScheduler.class);
    private final OrderService orderService;

    public OrderTimeoutScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void cancelExpiredOrders() {
        try {
            List<Long> ids = orderService.findExpiredPendingIds();
            for (Long id : ids) {
                try {
                    if (orderService.cancelExpired(id)) log.info("订单超时自动取消 orderId={}", id);
                } catch (Exception e) {
                    log.error("取消超时订单失败 orderId={}", id, e);
                }
            }
        } catch (Exception e) {
            log.error("订单超时任务扫描失败", e);
        }
    }
}
