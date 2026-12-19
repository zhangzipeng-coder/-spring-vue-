package com.shiguang.mall.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class KbBuildWorker {
    private final KbBuildService buildService;

    public KbBuildWorker(KbBuildService buildService) {
        this.buildService = buildService;
    }

    @Async("jobExecutor")
    public void runBuildJob(Long jobId, Long documentId, Long versionId) {
        buildService.runBuildJob(jobId, documentId, versionId);
    }

    @Async("jobExecutor")
    public void runProductSync(Long jobId, Long adminId) {
        buildService.runProductSyncJob(jobId, adminId);
    }
}
