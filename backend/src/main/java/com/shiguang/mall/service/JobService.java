package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.JobExecutionMapper;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class JobService {
    private static final Object JOB_LOCK = new Object();
    private final JobExecutionMapper jobMapper;

    public JobService(JobExecutionMapper jobMapper) {
        this.jobMapper = jobMapper;
    }

    /** 同类型仅允许一个 RUNNING；已有则返回 null。 */
    public Entities.JobExecution tryStart(String jobType, Long triggeredBy, Map<String, Object> params) {
        synchronized (JOB_LOCK) {
            Long running = jobMapper.selectCount(Wrappers.<Entities.JobExecution>lambdaQuery()
                    .eq(Entities.JobExecution::getJobType, jobType).eq(Entities.JobExecution::getStatus, "RUNNING"));
            if (running != null && running > 0) return null;
            return createRunning(jobType, triggeredBy, params);
        }
    }

    /** 不按类型做互斥的创建（KB_BUILD 按文档互斥由知识库服务保证）。 */
    public Entities.JobExecution createRunning(String jobType, Long triggeredBy, Map<String, Object> params) {
        Entities.JobExecution job = new Entities.JobExecution();
        job.setJobType(jobType);
        job.setStatus("RUNNING");
        job.setTriggeredBy(triggeredBy);
        job.setParams(JsonUtils.toJson(params == null ? Map.of() : params));
        job.setStartedAt(LocalDateTime.now());
        jobMapper.insert(job);
        return job;
    }

    public Entities.JobExecution requireRunning(Long jobId, String jobType) {
        Entities.JobExecution job = jobMapper.selectById(jobId);
        if (job == null || !Objects.equals(jobType, job.getJobType()) || !"RUNNING".equals(job.getStatus())) {
            throw BizException.conflict("JOB_RUNNING", "任务状态已变化");
        }
        return job;
    }

    public void markSuccess(Long jobId, Object result) {
        jobMapper.update(null, Wrappers.<Entities.JobExecution>lambdaUpdate()
                .eq(Entities.JobExecution::getId, jobId).eq(Entities.JobExecution::getStatus, "RUNNING")
                .set(Entities.JobExecution::getStatus, "SUCCESS")
                .set(Entities.JobExecution::getResult, JsonUtils.toJson(result))
                .set(Entities.JobExecution::getFinishedAt, LocalDateTime.now()));
    }

    public void markFailed(Long jobId, String error) {
        markFailed(jobId, error, null);
    }

    public void markFailed(Long jobId, String error, Object partialResult) {
        String msg = error == null || error.isBlank() ? "任务执行失败" : error;
        if (msg.length() > 1000) msg = msg.substring(0, 1000);
        var update = Wrappers.<Entities.JobExecution>lambdaUpdate()
                .eq(Entities.JobExecution::getId, jobId).eq(Entities.JobExecution::getStatus, "RUNNING")
                .set(Entities.JobExecution::getStatus, "FAILED")
                .set(Entities.JobExecution::getErrorMessage, msg)
                .set(Entities.JobExecution::getFinishedAt, LocalDateTime.now());
        if (partialResult != null) update.set(Entities.JobExecution::getResult, JsonUtils.toJson(partialResult));
        jobMapper.update(null, update);
    }

    public PageResult<Map<String, Object>> list(String jobType, String status, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.JobExecution> mp = new Page<>(p, s);
        IPage<Entities.JobExecution> result = jobMapper.selectPage(mp, Wrappers.<Entities.JobExecution>lambdaQuery()
                .eq(jobType != null && !jobType.isBlank(), Entities.JobExecution::getJobType, jobType)
                .eq(status != null && !status.isBlank(), Entities.JobExecution::getStatus, status)
                .orderByDesc(Entities.JobExecution::getStartedAt).orderByDesc(Entities.JobExecution::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.JobExecution j : result.getRecords()) list.add(view(j, false));
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public Map<String, Object> detail(Long id) {
        Entities.JobExecution j = jobMapper.selectById(id);
        if (j == null) throw BizException.notFound("任务不存在");
        return view(j, true);
    }

    private Map<String, Object> view(Entities.JobExecution j, boolean full) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", j.getId());
        m.put("jobType", j.getJobType());
        m.put("status", j.getStatus());
        m.put("triggeredBy", j.getTriggeredBy());
        m.put("startedAt", j.getStartedAt());
        m.put("finishedAt", j.getFinishedAt());
        Long duration = null;
        if (j.getStartedAt() != null && j.getFinishedAt() != null) {
            duration = Duration.between(j.getStartedAt(), j.getFinishedAt()).toMillis();
        }
        m.put("durationMs", duration);
        m.put("errorMessage", j.getErrorMessage());
        m.put("result", j.getResult() == null ? null : JsonUtils.parseMap(j.getResult()));
        if (full) m.put("params", j.getParams() == null ? null : JsonUtils.parseMap(j.getParams()));
        return m;
    }

    /** 应用启动恢复：遗留 RUNNING 任务置 FAILED。 */
    public int recoverRunningJobs() {
        return jobMapper.update(null, Wrappers.<Entities.JobExecution>lambdaUpdate()
                .eq(Entities.JobExecution::getStatus, "RUNNING")
                .set(Entities.JobExecution::getStatus, "FAILED")
                .set(Entities.JobExecution::getErrorMessage, "APP_RESTARTED: 应用重启，任务中断")
                .set(Entities.JobExecution::getFinishedAt, LocalDateTime.now()));
    }

    public boolean hasRunning(String jobType) {
        Long running = jobMapper.selectCount(Wrappers.<Entities.JobExecution>lambdaQuery()
                .eq(Entities.JobExecution::getJobType, jobType).eq(Entities.JobExecution::getStatus, "RUNNING"));
        return running != null && running > 0;
    }
}
