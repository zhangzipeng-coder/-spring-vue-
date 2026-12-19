package com.shiguang.mall.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.RecEvalReportMapper;
import com.shiguang.mall.service.JobService;
import com.shiguang.mall.service.RecConfigService;
import com.shiguang.mall.service.RecJobService;
import com.shiguang.mall.service.RecommendService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminRecController {
    private final RecommendService recommendService;
    private final RecConfigService configService;
    private final RecJobService recJobService;
    private final RecEvalReportMapper evalReportMapper;
    private final JobService jobService;

    public AdminRecController(RecommendService recommendService, RecConfigService configService, RecJobService recJobService,
                              RecEvalReportMapper evalReportMapper, JobService jobService) {
        this.recommendService = recommendService;
        this.configService = configService;
        this.recJobService = recJobService;
        this.evalReportMapper = evalReportMapper;
        this.jobService = jobService;
    }

    @GetMapping("/rec/dashboard")
    public ApiResponse<Map<String, Object>> dashboard(@RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        return ApiResponse.ok(recommendService.dashboard(from, to));
    }

    @GetMapping("/rec/configs")
    public ApiResponse<PageResult<Map<String, Object>>> configs(@RequestParam(required = false) Integer page,
                                                                @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(configService.list(page, size));
    }

    @PostMapping("/rec/configs")
    public ApiResponse<Map<String, Object>> createConfig(@RequestBody JsonNode body) {
        return ApiResponse.ok(configService.create(body, SecurityUtils.requireAdmin().id()));
    }

    @PostMapping("/rec/configs/{id}/rollback")
    public ApiResponse<Map<String, Object>> rollback(@PathVariable Long id) {
        return ApiResponse.ok(configService.rollback(id, SecurityUtils.requireAdmin().id()));
    }

    @PostMapping("/rec/jobs")
    public ResponseEntity<ApiResponse<Map<String, Object>>> triggerJob(@Valid @RequestBody Dtos.TriggerJobReq req) {
        Map<String, Object> data = recJobService.trigger(req.jobType(), SecurityUtils.requireAdmin().id());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(data));
    }

    @GetMapping("/rec/eval-reports")
    public ApiResponse<PageResult<Map<String, Object>>> evalReports(@RequestParam(required = false) String batchId,
                                                                    @RequestParam(required = false) String algorithm,
                                                                    @RequestParam(required = false) Integer page,
                                                                    @RequestParam(required = false) Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.RecEvalReport> mp = new Page<>(p, s);
        IPage<Entities.RecEvalReport> result = evalReportMapper.selectPage(mp, Wrappers.<Entities.RecEvalReport>lambdaQuery()
                .eq(batchId != null && !batchId.isBlank(), Entities.RecEvalReport::getBatchId, batchId)
                .eq(algorithm != null && !algorithm.isBlank(), Entities.RecEvalReport::getAlgorithm, algorithm)
                .orderByDesc(Entities.RecEvalReport::getCreatedAt).orderByDesc(Entities.RecEvalReport::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.RecEvalReport r : result.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("batchId", r.getBatchId());
            m.put("algorithm", r.getAlgorithm());
            m.put("k", r.getK());
            m.put("params", r.getParams() == null ? null : JsonUtils.parseMap(r.getParams()));
            m.put("datasetStart", r.getDatasetStart());
            m.put("datasetEnd", r.getDatasetEnd());
            m.put("sampleUsers", r.getSampleUsers());
            m.put("precisionAtK", r.getPrecisionAtK());
            m.put("recallAtK", r.getRecallAtK());
            m.put("ndcgAtK", r.getNdcgAtK());
            m.put("coverage", r.getCoverage());
            m.put("diversity", r.getDiversity());
            m.put("createdBy", r.getCreatedBy());
            m.put("createdAt", r.getCreatedAt());
            list.add(m);
        }
        return ApiResponse.ok(new PageResult<>(list, result.getTotal(), p, s));
    }

    @GetMapping("/jobs")
    public ApiResponse<PageResult<Map<String, Object>>> jobs(@RequestParam(required = false) String jobType,
                                                             @RequestParam(required = false) String status,
                                                             @RequestParam(required = false) Integer page,
                                                             @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(jobService.list(jobType, status, page, size));
    }

    @GetMapping("/jobs/{id}")
    public ApiResponse<Map<String, Object>> jobDetail(@PathVariable Long id) {
        return ApiResponse.ok(jobService.detail(id));
    }
}
