package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.ai.AiClient;
import com.shiguang.mall.ai.VectorIndexService;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.config.AiProperties;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.KbChunkMapper;
import com.shiguang.mall.mapper.KbDocumentMapper;
import com.shiguang.mall.mapper.KbDocumentVersionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class KbService {
    private static final Logger log = LoggerFactory.getLogger(KbService.class);
    private static final Set<String> MANUAL_TYPES = Set.of("FAQ", "POLICY", "GUIDE");

    private final KbDocumentMapper docMapper;
    private final KbDocumentVersionMapper versionMapper;
    private final KbChunkMapper chunkMapper;
    private final JobService jobService;
    private final KbBuildWorker worker;
    private final AiClient aiClient;
    private final AiProperties props;
    private final VectorIndexService vectorIndex;
    private final TransactionTemplate tx;
    private final Map<Long, Object> docLocks = new ConcurrentHashMap<>();

    public KbService(KbDocumentMapper docMapper, KbDocumentVersionMapper versionMapper, KbChunkMapper chunkMapper,
                     JobService jobService, KbBuildWorker worker, AiClient aiClient, AiProperties props,
                     VectorIndexService vectorIndex, TransactionTemplate tx) {
        this.docMapper = docMapper;
        this.versionMapper = versionMapper;
        this.chunkMapper = chunkMapper;
        this.jobService = jobService;
        this.worker = worker;
        this.aiClient = aiClient;
        this.props = props;
        this.vectorIndex = vectorIndex;
        this.tx = tx;
    }

    private Object lockOf(Long docId) {
        return docLocks.computeIfAbsent(docId, k -> new Object());
    }

    public PageResult<Map<String, Object>> list(String docType, String sourceType, String status, String keyword, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.KbDocument> mp = new Page<>(p, s);
        IPage<Entities.KbDocument> result = docMapper.selectPage(mp, Wrappers.<Entities.KbDocument>lambdaQuery()
                .eq(docType != null && !docType.isBlank(), Entities.KbDocument::getDocType, docType)
                .eq(sourceType != null && !sourceType.isBlank(), Entities.KbDocument::getSourceType, sourceType)
                .eq(status != null && !status.isBlank(), Entities.KbDocument::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), Entities.KbDocument::getTitle, keyword == null ? null : keyword.trim())
                .orderByDesc(Entities.KbDocument::getUpdatedAt).orderByDesc(Entities.KbDocument::getId));
        List<Long> docIds = result.getRecords().stream().map(Entities.KbDocument::getId).toList();
        Map<Long, List<Entities.KbDocumentVersion>> versionsByDoc = new HashMap<>();
        if (!docIds.isEmpty()) {
            for (Entities.KbDocumentVersion v : versionMapper.selectList(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                    .in(Entities.KbDocumentVersion::getDocumentId, docIds).orderByDesc(Entities.KbDocumentVersion::getVersionNo))) {
                versionsByDoc.computeIfAbsent(v.getDocumentId(), k -> new ArrayList<>()).add(v);
            }
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.KbDocument d : result.getRecords()) list.add(docRow(d, versionsByDoc.getOrDefault(d.getId(), List.of())));
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    private Map<String, Object> docRow(Entities.KbDocument d, List<Entities.KbDocumentVersion> versions) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("title", d.getTitle());
        m.put("docType", d.getDocType());
        m.put("sourceType", d.getSourceType());
        m.put("sourceId", d.getSourceId());
        m.put("status", d.getStatus());
        m.put("activeVersionId", d.getActiveVersionId());
        Integer activeNo = null;
        Long draftId = null, buildingId = null;
        for (Entities.KbDocumentVersion v : versions) {
            if (v.getId().equals(d.getActiveVersionId())) activeNo = v.getVersionNo();
            if ("DRAFT".equals(v.getStatus()) && draftId == null) draftId = v.getId();
            if ("BUILDING".equals(v.getStatus()) && buildingId == null) buildingId = v.getId();
        }
        m.put("activeVersionNo", activeNo);
        m.put("draftVersionId", draftId);
        m.put("buildingVersionId", buildingId);
        m.put("updatedAt", d.getUpdatedAt());
        m.put("createdAt", d.getCreatedAt());
        return m;
    }

    public Map<String, Object> createManual(Dtos.KbCreateReq req, Long adminId) {
        String docType = req.docType() == null ? "" : req.docType().trim();
        if (!MANUAL_TYPES.contains(docType)) throw BizException.validation("手工文档类型只能为 FAQ、POLICY 或 GUIDE");
        String title = req.title().trim();
        if (title.isEmpty() || title.length() > 150) throw BizException.validation("文档标题长度需为 1-150 字");
        String content = req.content();
        if (content == null || content.isEmpty() || content.length() > 50000) throw BizException.validation("文档内容长度需为 1-50000 字");
        LocalDateTime now = LocalDateTime.now();
        Entities.KbDocument doc = new Entities.KbDocument();
        doc.setTitle(title);
        doc.setDocType(docType);
        doc.setSourceType("MANUAL");
        doc.setSourceId(null);
        doc.setStatus("DRAFT");
        doc.setCreatedBy(adminId);
        doc.setCreatedAt(now);
        doc.setUpdatedAt(now);
        Entities.KbDocumentVersion version = new Entities.KbDocumentVersion();
        docMapper.insert(doc);
        version.setDocumentId(doc.getId());
        version.setVersionNo(1);
        version.setStatus("DRAFT");
        version.setContent(content);
        version.setContentHash(KbBuildService.sha256(content));
        version.setChunkCount(0);
        version.setCreatedBy(adminId);
        version.setCreatedAt(now);
        version.setUpdatedAt(now);
        versionMapper.insert(version);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("documentId", doc.getId());
        result.put("versionId", version.getId());
        result.put("versionNo", 1);
        result.put("status", "DRAFT");
        return result;
    }

    public Map<String, Object> detail(Long id) {
        Entities.KbDocument doc = docMapper.selectById(id);
        if (doc == null) throw BizException.notFound("知识文档不存在");
        List<Entities.KbDocumentVersion> versions = versionMapper.selectList(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                .eq(Entities.KbDocumentVersion::getDocumentId, id).orderByDesc(Entities.KbDocumentVersion::getVersionNo));
        Map<String, Object> docMap = new LinkedHashMap<>();
        docMap.put("id", doc.getId());
        docMap.put("title", doc.getTitle());
        docMap.put("docType", doc.getDocType());
        docMap.put("sourceType", doc.getSourceType());
        docMap.put("sourceId", doc.getSourceId());
        docMap.put("status", doc.getStatus());
        docMap.put("activeVersionId", doc.getActiveVersionId());
        docMap.put("createdBy", doc.getCreatedBy());
        docMap.put("createdAt", doc.getCreatedAt());
        docMap.put("updatedAt", doc.getUpdatedAt());
        docMap.put("deletedAt", doc.getDeletedAt());
        Map<String, Object> active = null;
        List<Map<String, Object>> vs = new ArrayList<>();
        Map<String, Object> draft = null;
        for (Entities.KbDocumentVersion v : versions) {
            Map<String, Object> vm = new LinkedHashMap<>();
            vm.put("id", v.getId());
            vm.put("versionNo", v.getVersionNo());
            vm.put("status", v.getStatus());
            vm.put("chunkCount", v.getChunkCount());
            vm.put("embeddingModel", v.getEmbeddingModel());
            vm.put("errorMessage", v.getErrorMessage());
            vm.put("createdBy", v.getCreatedBy());
            vm.put("createdAt", v.getCreatedAt());
            vm.put("activatedAt", v.getActivatedAt());
            vm.put("contentHash", v.getContentHash());
            vs.add(vm);
            if (v.getId().equals(doc.getActiveVersionId())) {
                active = new LinkedHashMap<>();
                active.put("id", v.getId());
                active.put("versionNo", v.getVersionNo());
                active.put("chunkCount", v.getChunkCount());
                active.put("activatedAt", v.getActivatedAt());
                active.put("embeddingModel", v.getEmbeddingModel());
            }
            if ("DRAFT".equals(v.getStatus()) && draft == null) {
                draft = new LinkedHashMap<>();
                draft.put("id", v.getId());
                draft.put("versionNo", v.getVersionNo());
                draft.put("content", v.getContent());
                draft.put("updatedAt", v.getUpdatedAt());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("document", docMap);
        result.put("activeVersion", active);
        result.put("versions", vs);
        result.put("draft", draft);
        return result;
    }

    public Map<String, Object> update(Long id, Dtos.KbUpdateReq req, Long adminId) {
        Entities.KbDocument doc = docMapper.selectById(id);
        if (doc == null) throw BizException.notFound("知识文档不存在");
        if ("PRODUCT".equals(doc.getSourceType())) throw BizException.badRequest("KB_DOC_NOT_EDITABLE", "商品资料文档由系统维护，不可手工编辑");
        if (doc.getDeletedAt() != null) throw BizException.notFound("知识文档不存在");
        if (req.title() != null) {
            String title = req.title().trim();
            if (title.isEmpty() || title.length() > 150) throw BizException.validation("文档标题长度需为 1-150 字");
            doc.setTitle(title);
        }
        String content = req.content();
        if (content == null || content.isEmpty() || content.length() > 50000) throw BizException.validation("文档内容长度需为 1-50000 字");
        LocalDateTime now = LocalDateTime.now();
        synchronized (lockOf(id)) {
            Entities.KbDocumentVersion draft = versionMapper.selectOne(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                    .eq(Entities.KbDocumentVersion::getDocumentId, id).eq(Entities.KbDocumentVersion::getStatus, "DRAFT")
                    .orderByDesc(Entities.KbDocumentVersion::getVersionNo).last("LIMIT 1"));
            if (draft != null) {
                draft.setContent(content);
                draft.setContentHash(KbBuildService.sha256(content));
                draft.setUpdatedAt(now);
                versionMapper.updateById(draft);
            } else {
                Entities.KbDocumentVersion latest = versionMapper.selectOne(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                        .eq(Entities.KbDocumentVersion::getDocumentId, id).orderByDesc(Entities.KbDocumentVersion::getVersionNo).last("LIMIT 1"));
                draft = new Entities.KbDocumentVersion();
                draft.setDocumentId(id);
                draft.setVersionNo(latest == null ? 1 : latest.getVersionNo() + 1);
                draft.setStatus("DRAFT");
                draft.setContent(content);
                draft.setContentHash(KbBuildService.sha256(content));
                draft.setChunkCount(0);
                draft.setCreatedBy(adminId);
                draft.setCreatedAt(now);
                draft.setUpdatedAt(now);
                versionMapper.insert(draft);
            }
            doc.setUpdatedAt(now);
            docMapper.updateById(doc);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("documentId", id);
            result.put("draftVersionId", draft.getId());
            result.put("versionNo", draft.getVersionNo());
            result.put("contentHash", draft.getContentHash());
            return result;
        }
    }

    public Map<String, Object> versionDetail(Long versionId) {
        Entities.KbDocumentVersion v = versionMapper.selectById(versionId);
        if (v == null) throw BizException.notFound("知识库版本不存在");
        List<Entities.KbChunk> chunks = chunkMapper.selectList(Wrappers.<Entities.KbChunk>lambdaQuery()
                .eq(Entities.KbChunk::getVersionId, versionId).orderByAsc(Entities.KbChunk::getChunkIndex));
        List<Map<String, Object>> chunkList = new ArrayList<>();
        for (Entities.KbChunk c : chunks) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("chunkIndex", c.getChunkIndex());
            cm.put("content", c.getContent());
            cm.put("charCount", c.getContent() == null ? 0 : c.getContent().length());
            cm.put("embeddingDim", c.getEmbeddingDim());
            chunkList.add(cm);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", v.getId());
        m.put("documentId", v.getDocumentId());
        m.put("versionNo", v.getVersionNo());
        m.put("status", v.getStatus());
        m.put("content", v.getContent());
        m.put("contentHash", v.getContentHash());
        m.put("chunkCount", v.getChunkCount());
        m.put("embeddingModel", v.getEmbeddingModel());
        m.put("errorMessage", v.getErrorMessage());
        m.put("createdAt", v.getCreatedAt());
        m.put("activatedAt", v.getActivatedAt());
        m.put("chunks", chunkList);
        return m;
    }

    public Map<String, Object> publish(Long versionId, Long adminId) {
        aiClient.requireConfigured();
        Entities.KbDocumentVersion initial = versionMapper.selectById(versionId);
        if (initial == null) throw BizException.notFound("知识库版本不存在");
        Long docId = initial.getDocumentId();
        synchronized (lockOf(docId)) {
            Entities.KbDocument doc = docMapper.selectById(docId);
            if (doc == null || doc.getDeletedAt() != null) throw BizException.notFound("知识文档不存在");
            if ("PRODUCT".equals(doc.getSourceType())) throw BizException.badRequest("KB_DOC_NOT_EDITABLE", "商品资料文档由同步任务发布，不支持手工发布");
            Long building = versionMapper.selectCount(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                    .eq(Entities.KbDocumentVersion::getDocumentId, docId).eq(Entities.KbDocumentVersion::getStatus, "BUILDING"));
            if (building != null && building > 0) throw BizException.conflict("KB_BUILD_IN_PROGRESS", "该文档已有构建中的版本");
            Entities.KbDocumentVersion version = versionMapper.selectById(versionId);
            if (version == null || !docId.equals(version.getDocumentId())) throw BizException.notFound("知识库版本不存在");
            if (!"DRAFT".equals(version.getStatus()) && !"FAILED".equals(version.getStatus())) {
                throw BizException.conflict("VALIDATION_ERROR", "仅草稿或构建失败的版本可发布");
            }
            Entities.KbDocumentVersion latest = versionMapper.selectOne(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                    .eq(Entities.KbDocumentVersion::getDocumentId, docId)
                    .in(Entities.KbDocumentVersion::getStatus, List.of("DRAFT", "FAILED"))
                    .orderByDesc(Entities.KbDocumentVersion::getVersionNo).last("LIMIT 1"));
            if (latest == null || !latest.getId().equals(versionId)) {
                throw BizException.conflict("VALIDATION_ERROR", "仅最新的草稿或失败版本可发布");
            }
            LocalDateTime now = LocalDateTime.now();
            chunkMapper.delete(Wrappers.<Entities.KbChunk>lambdaQuery().eq(Entities.KbChunk::getVersionId, versionId));
            versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                    .eq(Entities.KbDocumentVersion::getId, versionId)
                    .set(Entities.KbDocumentVersion::getStatus, "BUILDING")
                    .set(Entities.KbDocumentVersion::getChunkCount, 0)
                    .set(Entities.KbDocumentVersion::getErrorMessage, null)
                    .set(Entities.KbDocumentVersion::getUpdatedAt, now));
            Entities.JobExecution job = jobService.createRunning("KB_BUILD", adminId, Map.of("documentId", docId, "versionId", versionId));
            try {
                worker.runBuildJob(job.getId(), docId, versionId);
            } catch (Exception e) {
                jobService.markFailed(job.getId(), "KB_BUILD_SUBMIT_FAILED: " + e.getMessage());
                versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                        .eq(Entities.KbDocumentVersion::getId, versionId).eq(Entities.KbDocumentVersion::getStatus, "BUILDING")
                        .set(Entities.KbDocumentVersion::getStatus, "FAILED")
                        .set(Entities.KbDocumentVersion::getErrorMessage, "KB_BUILD_SUBMIT_FAILED")
                        .set(Entities.KbDocumentVersion::getUpdatedAt, LocalDateTime.now()));
                throw new BizException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "发布任务提交失败");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("jobId", job.getId());
            result.put("documentId", docId);
            result.put("versionId", versionId);
            result.put("status", "BUILDING");
            return result;
        }
    }

    public Map<String, Object> rollback(Long docId, Long versionId, Long adminId) {
        synchronized (lockOf(docId)) {
            Entities.KbDocument doc = docMapper.selectById(docId);
            if (doc == null || doc.getDeletedAt() != null) throw BizException.notFound("知识文档不存在");
            Long building = versionMapper.selectCount(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                    .eq(Entities.KbDocumentVersion::getDocumentId, docId).eq(Entities.KbDocumentVersion::getStatus, "BUILDING"));
            if (building != null && building > 0) throw BizException.conflict("KB_BUILD_IN_PROGRESS", "该文档正在构建新版本，暂不可回滚");
            Entities.KbDocumentVersion target = versionMapper.selectById(versionId);
            if (target == null || !docId.equals(target.getDocumentId())) throw BizException.notFound("目标版本不存在");
            if (!"SUPERSEDED".equals(target.getStatus())) throw BizException.conflict("VALIDATION_ERROR", "仅历史生效版本（SUPERSEDED）可回滚");
            if (target.getChunkCount() == null || target.getChunkCount() <= 0) throw BizException.conflict("VALIDATION_ERROR", "目标版本没有有效分块");
            if (!props.getEmbeddingModel().equals(target.getEmbeddingModel())) {
                throw BizException.conflict("KB_EMBEDDING_MODEL_MISMATCH", "目标版本的嵌入模型与当前配置不一致");
            }
            tx.executeWithoutResult(status -> {
                LocalDateTime now = LocalDateTime.now();
                versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                        .eq(Entities.KbDocumentVersion::getDocumentId, docId)
                        .eq(Entities.KbDocumentVersion::getStatus, "ACTIVE")
                        .set(Entities.KbDocumentVersion::getStatus, "SUPERSEDED")
                        .set(Entities.KbDocumentVersion::getUpdatedAt, now));
                versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                        .eq(Entities.KbDocumentVersion::getId, versionId)
                        .set(Entities.KbDocumentVersion::getStatus, "ACTIVE")
                        .set(Entities.KbDocumentVersion::getActivatedAt, now)
                        .set(Entities.KbDocumentVersion::getUpdatedAt, now));
                docMapper.update(null, Wrappers.<Entities.KbDocument>lambdaUpdate()
                        .eq(Entities.KbDocument::getId, docId)
                        .set(Entities.KbDocument::getActiveVersionId, versionId)
                        .set(Entities.KbDocument::getStatus, "PUBLISHED")
                        .set(Entities.KbDocument::getDeletedAt, null)
                        .set(Entities.KbDocument::getUpdatedAt, now));
            });
            try { vectorIndex.refresh(); } catch (Exception e) { log.error("回滚后刷新向量索引失败", e); }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("documentId", docId);
            result.put("activeVersionId", versionId);
            result.put("activeVersionNo", target.getVersionNo());
            return result;
        }
    }

    public void deleteDoc(Long docId) {
        synchronized (lockOf(docId)) {
            Entities.KbDocument doc = docMapper.selectById(docId);
            if (doc == null || doc.getDeletedAt() != null) throw BizException.notFound("知识文档不存在");
            if ("PRODUCT".equals(doc.getSourceType())) {
                throw BizException.badRequest("KB_DOC_NOT_EDITABLE", "商品资料文档不可手工删除");
            }
            Long building = versionMapper.selectCount(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                    .eq(Entities.KbDocumentVersion::getDocumentId, docId).eq(Entities.KbDocumentVersion::getStatus, "BUILDING"));
            if (building != null && building > 0) throw BizException.conflict("KB_BUILD_IN_PROGRESS", "该文档正在构建新版本，暂不可删除");
            docMapper.update(null, Wrappers.<Entities.KbDocument>lambdaUpdate()
                    .eq(Entities.KbDocument::getId, docId)
                    .set(Entities.KbDocument::getStatus, "ARCHIVED")
                    .set(Entities.KbDocument::getDeletedAt, LocalDateTime.now())
                    .set(Entities.KbDocument::getUpdatedAt, LocalDateTime.now()));
            try { vectorIndex.refresh(); } catch (Exception e) { log.error("归档后刷新向量索引失败", e); }
        }
    }

    public Map<String, Object> triggerProductSync(Long adminId) {
        Entities.JobExecution job = jobService.tryStart("KB_PRODUCT_SYNC", adminId, Map.of());
        if (job == null) throw BizException.conflict("JOB_RUNNING", "商品资料同步任务正在运行中");
        worker.runProductSync(job.getId(), adminId);
        return Map.of("jobId", job.getId());
    }

    @org.springframework.scheduling.annotation.Scheduled(cron = "0 0 4 * * *")
    public void scheduleProductSync() {
        try {
            triggerProductSync(null);
        } catch (BizException e) {
            if (!"JOB_RUNNING".equals(e.getCode())) log.warn("定时商品资料同步触发失败: {}", e.getMessage());
        } catch (Exception e) {
            log.error("定时商品资料同步触发失败", e);
        }
    }
}
