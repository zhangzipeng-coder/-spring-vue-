package com.shiguang.mall.service;

import com.shiguang.mall.common.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class RecJobWorker {
    private static final Logger log = LoggerFactory.getLogger(RecJobWorker.class);
    private final JobService jobService;
    private final RecComputeService computeService;

    public RecJobWorker(JobService jobService, RecComputeService computeService) {
        this.jobService = jobService;
        this.computeService = computeService;
    }

    @Async("jobExecutor")
    public void run(Long jobId, String jobType, Long adminId) {
        try {
            jobService.requireRunning(jobId, jobType);
            Object result = switch (jobType) {
                case "REC_STAT" -> computeService.computeStat();
                case "REC_SIMILARITY" -> computeService.computeSimilarity();
                case "REC_PROFILE_FULL" -> computeService.computeProfileFull();
                case "REC_EVAL" -> computeService.computeEval(adminId);
                default -> throw new IllegalArgumentException("未知任务类型：" + jobType);
            };
            jobService.markSuccess(jobId, result);
        } catch (Throwable e) {
            log.error("后台任务失败 jobId={} jobType={}: {}", jobId, jobType, e.getMessage(), e);
            String msg = e instanceof BizException b ? (b.getCode() + ": " + b.getMessage()) : sanitize(e.getMessage());
            jobService.markFailed(jobId, msg);
        }
    }

    private String sanitize(String message) {
        if (message == null || message.isBlank()) return "任务执行失败";
        if (message.contains("SQL") || message.contains("###") || message.contains("java.")) return "任务执行失败（内部错误，请查看服务日志）";
        return message;
    }
}
