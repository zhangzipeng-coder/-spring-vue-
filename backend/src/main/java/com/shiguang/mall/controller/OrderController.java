package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.OrderService;
import com.shiguang.mall.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class OrderController {
    private final OrderService orderService;
    private final ReviewService reviewService;

    public OrderController(OrderService orderService, ReviewService reviewService) {
        this.orderService = orderService;
        this.reviewService = reviewService;
    }

    @PostMapping("/orders")
    public ApiResponse<Map<String, Object>> create(@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                   @Valid @RequestBody Dtos.CreateOrderReq req) {
        Long userId = SecurityUtils.requireUserId();
        try {
            return ApiResponse.ok(orderService.create(userId, idempotencyKey, req));
        } catch (DuplicateKeyException e) {
            if (idempotencyKey == null) throw e;
            Map<String, Object> existing = orderService.findByIdempotency(userId, idempotencyKey);
            if (existing != null) return ApiResponse.ok(existing);
            throw e;
        }
    }

    @GetMapping("/orders")
    public ApiResponse<PageResult<Map<String, Object>>> list(@RequestParam(required = false) String status,
                                                             @RequestParam(required = false) Integer page,
                                                             @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(orderService.listMine(SecurityUtils.requireUserId(), status, page, size));
    }

    @GetMapping("/orders/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(orderService.detailMine(SecurityUtils.requireUserId(), id));
    }

    @PostMapping("/orders/{id}/pay")
    public ApiResponse<Map<String, Object>> pay(@PathVariable Long id) {
        return ApiResponse.ok(orderService.pay(SecurityUtils.requireUserId(), id));
    }

    @PostMapping("/orders/{id}/cancel")
    public ApiResponse<Map<String, Object>> cancel(@PathVariable Long id, @Valid @RequestBody(required = false) Dtos.CancelReq req) {
        return ApiResponse.ok(orderService.cancelByUser(SecurityUtils.requireUserId(), id, req == null ? null : req.reason()));
    }

    @PostMapping("/orders/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirm(@PathVariable Long id) {
        return ApiResponse.ok(orderService.confirm(SecurityUtils.requireUserId(), id));
    }

    @PostMapping("/reviews")
    public ApiResponse<Map<String, Object>> createReview(@Valid @RequestBody Dtos.ReviewCreateReq req) {
        return ApiResponse.ok(reviewService.create(SecurityUtils.requireUserId(), req));
    }

    @GetMapping("/reviews/me")
    public ApiResponse<PageResult<Map<String, Object>>> myReviews(@RequestParam(required = false) Integer page,
                                                                  @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(reviewService.myReviews(SecurityUtils.requireUserId(), page, size));
    }
}
