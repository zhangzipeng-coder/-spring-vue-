package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.ai.VectorIndexService;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.AiMessageMapper;
import com.shiguang.mall.mapper.KbChunkMapper;
import com.shiguang.mall.mapper.KbDocumentVersionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** 应用启动恢复（4.8 / 8.3 / 8.4）：清理遗留 RUNNING / BUILDING / STREAMING 状态并重建向量索引。 */
@Component
public class StartupRecovery {
    private static final Logger log = LoggerFactory.getLogger(StartupRecovery.class);
    private final JobService jobService;
    private final KbDocumentVersionMapper versionMapper;
    private final KbChunkMapper chunkMapper;
    private final AiMessageMapper messageMapper;
    private final VectorIndexService vectorIndex;

    public StartupRecovery(JobService jobService, KbDocumentVersionMapper versionMapper, KbChunkMapper chunkMapper,
                           AiMessageMapper messageMapper, VectorIndexService vectorIndex) {
        this.jobService = jobService;
        this.versionMapper = versionMapper;
        this.chunkMapper = chunkMapper;
        this.messageMapper = messageMapper;
        this.vectorIndex = vectorIndex;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(0)
    public void recover() {
        int jobs = jobService.recoverRunningJobs();
        List<Entities.KbDocumentVersion> building = versionMapper.selectList(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                .eq(Entities.KbDocumentVersion::getStatus, "BUILDING"));
        for (Entities.KbDocumentVersion v : building) {
            chunkMapper.delete(Wrappers.<Entities.KbChunk>lambdaQuery().eq(Entities.KbChunk::getVersionId, v.getId()));
            versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                    .eq(Entities.KbDocumentVersion::getId, v.getId()).eq(Entities.KbDocumentVersion::getStatus, "BUILDING")
                    .set(Entities.KbDocumentVersion::getStatus, "FAILED")
                    .set(Entities.KbDocumentVersion::getErrorMessage, "KB_INTERRUPTED")
                    .set(Entities.KbDocumentVersion::getUpdatedAt, LocalDateTime.now()));
        }
        int messages = messageMapper.update(null, Wrappers.<Entities.AiMessage>lambdaUpdate()
                .eq(Entities.AiMessage::getStatus, "STREAMING")
                .set(Entities.AiMessage::getStatus, "FAILED")
                .set(Entities.AiMessage::getErrorCode, "AI_INTERRUPTED")
                .set(Entities.AiMessage::getFinishReason, "interrupted")
                .set(Entities.AiMessage::getUpdatedAt, LocalDateTime.now()));
        vectorIndex.refresh();
        log.info("启动恢复完成：中断任务 {} 个，构建中版本 {} 个，流式消息 {} 条", jobs, building.size(), messages);
    }
}
