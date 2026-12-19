package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.DashboardService;
import com.shiguang.mall.service.KbService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminAiKbController {
    private final DashboardService dashboardService;
    private final KbService kbService;
    private final com.shiguang.mall.service.AiSessionService aiSessionService;

    public AdminAiKbController(DashboardService dashboardService, KbService kbService,
                               com.shiguang.mall.service.AiSessionService aiSessionService) {
        this.dashboardService = dashboardService;
        this.kbService = kbService;
        this.aiSessionService = aiSessionService;
    }

    @GetMapping("/dashboard/overview")
    public ApiResponse<Map<String, Object>> overview(@RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(dashboardService.overview(from, to));
    }

    @GetMapping("/ai/dashboard")
    public ApiResponse<Map<String, Object>> aiDashboard(@RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(aiSessionService.dashboard(from, to));
    }

    @GetMapping("/ai/quality/cases")
    public ApiResponse<PageResult<Map<String, Object>>> qualityCases(@RequestParam(required = false) String from,
                                                                     @RequestParam(required = false) String to,
                                                                     @RequestParam(required = false) String type,
                                                                     @RequestParam(required = false) Integer page,
                                                                     @RequestParam(required = false) Integer size) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(aiSessionService.qualityCases(from, to, type, page, size));
    }

    @GetMapping("/kb/documents")
    public ApiResponse<PageResult<Map<String, Object>>> documents(@RequestParam(required = false) String docType,
                                                                  @RequestParam(required = false) String sourceType,
                                                                  @RequestParam(required = false) String status,
                                                                  @RequestParam(required = false) String keyword,
                                                                  @RequestParam(required = false) Integer page,
                                                                  @RequestParam(required = false) Integer size) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(kbService.list(docType, sourceType, status, keyword, page, size));
    }

    @PostMapping("/kb/documents")
    public ApiResponse<Map<String, Object>> createDocument(@Valid @RequestBody Dtos.KbCreateReq req) {
        return ApiResponse.ok(kbService.createManual(req, SecurityUtils.requireAdmin().id()));
    }

    @GetMapping("/kb/documents/{id}")
    public ApiResponse<Map<String, Object>> documentDetail(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(kbService.detail(id));
    }

    @PutMapping("/kb/documents/{id}")
    public ApiResponse<Map<String, Object>> updateDocument(@PathVariable Long id, @Valid @RequestBody Dtos.KbUpdateReq req) {
        return ApiResponse.ok(kbService.update(id, req, SecurityUtils.requireAdmin().id()));
    }

    @GetMapping("/kb/versions/{versionId}")
    public ApiResponse<Map<String, Object>> versionDetail(@PathVariable Long versionId) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(kbService.versionDetail(versionId));
    }

    @PostMapping("/kb/versions/{versionId}/publish")
    public ResponseEntity<ApiResponse<Map<String, Object>>> publish(@PathVariable Long versionId) {
        Map<String, Object> data = kbService.publish(versionId, SecurityUtils.requireAdmin().id());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(data));
    }

    @PostMapping("/kb/documents/{id}/rollback")
    public ApiResponse<Map<String, Object>> rollback(@PathVariable Long id, @Valid @RequestBody Dtos.KbRollbackReq req) {
        return ApiResponse.ok(kbService.rollback(id, req.versionId(), SecurityUtils.requireAdmin().id()));
    }

    @DeleteMapping("/kb/documents/{id}")
    public ApiResponse<Void> deleteDocument(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        kbService.deleteDoc(id);
        return ApiResponse.ok();
    }

    @PostMapping("/kb/product-sync")
    public ResponseEntity<ApiResponse<Map<String, Object>>> productSync() {
        Map<String, Object> data = kbService.triggerProductSync(SecurityUtils.requireAdmin().id());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(data));
    }
}
