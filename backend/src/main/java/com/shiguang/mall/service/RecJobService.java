package com.shiguang.mall.service;

import com.shiguang.mall.common.BizException;
import com.shiguang.mall.entity.Entities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
public class RecJobService {
    private static final Logger log = LoggerFactory.getLogger(RecJobService.class);
    private static final Set<String> TRIGGERABLE = Set.of("REC_SIMILARITY", "REC_STAT", "REC_PROFILE_FULL", "REC_EVAL");

    private final JobService jobService;
    private final RecJobWorker worker;
    private final RecComputeService computeService;

    public RecJobService(JobService jobService, RecJobWorker worker, RecComputeService computeService) {
        this.jobService = jobService;
        this.worker = worker;
        this.computeService = computeService;
    }

    public Map<String, Object> trigger(String jobType, Long adminId) {
        if (jobType == null || !TRIGGERABLE.contains(jobType)) {
            throw BizException.validation("jobType 只能为 REC_SIMILARITY、REC_STAT、REC_PROFILE_FULL 或 REC_EVAL");
        }
        Entities.JobExecution job = jobService.tryStart(jobType, adminId, Map.of());
        if (job == null) throw BizException.conflict("JOB_RUNNING", "该类型任务正在运行中，请稍后再试");
        worker.run(job.getId(), jobType, adminId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("jobId", job.getId());
        result.put("jobType", jobType);
        result.put("status", "RUNNING");
        return result;
    }

    private void scheduledTrigger(String jobType) {
        try {
            Entities.JobExecution job = jobService.tryStart(jobType, null, Map.of());
            if (job != null) worker.run(job.getId(), jobType, null);
        } catch (Exception e) {
            log.error("定时任务触发失败 jobType={}", jobType, e);
        }
    }

    @Scheduled(cron = "0 5 * * * *")
    public void scheduleStat() { scheduledTrigger("REC_STAT"); }

    @Scheduled(cron = "0 30 2 * * *")
    public void scheduleSimilarity() { scheduledTrigger("REC_SIMILARITY"); }

    @Scheduled(cron = "0 0 3 * * *")
    public void scheduleProfileFull() { scheduledTrigger("REC_PROFILE_FULL"); }

    @Scheduled(cron = "0 30 3 * * SUN")
    public void scheduleEval() { scheduledTrigger("REC_EVAL"); }

    @Scheduled(fixedDelay = 600_000, initialDelay = 60_000)
    public void scheduleProfileIncremental() {
        try {
            int n = computeService.computeProfileIncremental();
            if (n > 0) log.info("画像增量任务重建用户数={}", n);
        } catch (Exception e) {
            log.error("画像增量任务失败", e);
        }
    }
}
