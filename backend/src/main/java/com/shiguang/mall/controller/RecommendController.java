package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.RecommendService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/recommendations")
public class RecommendController {
    private final RecommendService recommendService;

    public RecommendController(RecommendService recommendService) {
        this.recommendService = recommendService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> recommend(@RequestParam String scene,
                                                      @RequestParam(required = false) Integer size,
                                                      @RequestParam(required = false) Long contextProductId) {
        return ApiResponse.ok(recommendService.recommendForUser(SecurityUtils.requireUserId(), scene, size, contextProductId));
    }

    @PostMapping("/exposures")
    public ApiResponse<Map<String, Object>> exposures(@Valid @RequestBody Dtos.ExposureReq req) {
        return ApiResponse.ok(recommendService.reportExposures(SecurityUtils.requireUserId(), req.requestId(), req.productIds()));
    }

    @PostMapping("/feedback")
    public ApiResponse<Void> feedback(@Valid @RequestBody Dtos.RecFeedbackReq req) {
        if (!"DISLIKE".equals(req.type())) throw com.shiguang.mall.common.BizException.validation("反馈类型仅支持 DISLIKE");
        recommendService.dislike(SecurityUtils.requireUserId(), req.productId(), req.scene(), req.requestId());
        return ApiResponse.ok();
    }
}
