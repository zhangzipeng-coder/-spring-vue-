package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.shiguang.mall.ai.AiClient;
import com.shiguang.mall.ai.KbChunker;
import com.shiguang.mall.ai.PiiMasker;
import com.shiguang.mall.ai.VectorIndexService;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.config.AiProperties;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class KbBuildService {
    private static final Logger log = LoggerFactory.getLogger(KbBuildService.class);
    /**
     * kb_chunk 的“按版本删除 + 逐条插入”在并发事务下会因唯一索引间隙锁互相等待而死锁，
     * 因此同一进程内的版本构建串行执行（商品同步逐个调用同一构建入口，同样被串行化）。
     */
    private static final ReentrantLock BUILD_LOCK = new ReentrantLock(true);

    private final KbDocumentMapper docMapper;
    private final KbDocumentVersionMapper versionMapper;
    private final KbChunkMapper chunkMapper;
    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final AiClient aiClient;
    private final AiProperties props;
    private final VectorIndexService vectorIndex;
    private final JobService jobService;
    private final TransactionTemplate tx;

    public KbBuildService(KbDocumentMapper docMapper, KbDocumentVersionMapper versionMapper, KbChunkMapper chunkMapper,
                          ProductMapper productMapper, ProductCategoryMapper categoryMapper, AiClient aiClient,
                          AiProperties props, VectorIndexService vectorIndex, JobService jobService, TransactionTemplate tx) {
        this.docMapper = docMapper;
        this.versionMapper = versionMapper;
        this.chunkMapper = chunkMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.aiClient = aiClient;
        this.props = props;
        this.vectorIndex = vectorIndex;
        this.jobService = jobService;
        this.tx = tx;
    }

    /** 异步任务入口：KB_BUILD。 */
    public void runBuildJob(Long jobId, Long documentId, Long versionId) {
        try {
            jobService.requireRunning(jobId, "KB_BUILD");
            int chunkCount = buildVersionOrMarkFailed(versionId);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("documentId", documentId);
            result.put("versionId", versionId);
            result.put("chunkCount", chunkCount);
            jobService.markSuccess(jobId, result);
        } catch (Throwable e) {
            log.error("知识库版本构建失败 jobId={} versionId={}", jobId, versionId, e);
            jobService.markFailed(jobId, errorCodeAndMessage(e));
        }
    }

    /** 异步任务入口：KB_PRODUCT_SYNC。 */
    public void runProductSyncJob(Long jobId, Long adminId) {
        try {
            jobService.requireRunning(jobId, "KB_PRODUCT_SYNC");
            if (!aiClient.isConfigured()) {
                jobService.markFailed(jobId, "AI_NOT_CONFIGURED: AI 客服尚未配置，无法生成商品资料向量");
                return;
            }
            Map<String, Object> result = syncAllProducts();
            int failed = ((Number) result.get("failed")).intValue();
            if (failed > 0) {
                @SuppressWarnings("unchecked")
                List<String> failures = (List<String>) result.get("failures");
                String first = failures.isEmpty() ? "" : failures.get(0);
                jobService.markFailed(jobId, "KB_PRODUCT_SYNC_PARTIAL_FAILED: " + failed + " 个商品处理失败；" + first, result);
            } else {
                jobService.markSuccess(jobId, result);
            }
        } catch (Throwable e) {
            log.error("商品资料同步任务失败 jobId={}", jobId, e);
            jobService.markFailed(jobId, errorCodeAndMessage(e));
        }
    }

    private Map<String, Object> syncAllProducts() {
        LocalDateTime now = LocalDateTime.now();
        List<Entities.Product> products = productMapper.selectList(null);
        Map<Long, Entities.ProductCategory> cats = new HashMap<>();
        for (Entities.ProductCategory c : categoryMapper.selectList(null)) cats.put(c.getId(), c);
        int processed = 0, built = 0, skipped = 0, archived = 0, restored = 0, failed = 0;
        List<String> failures = new ArrayList<>();
        for (Entities.Product product : products) {
            processed++;
            try {
                Entities.KbDocument doc = docMapper.selectOne(Wrappers.<Entities.KbDocument>lambdaQuery()
                        .eq(Entities.KbDocument::getSourceType, "PRODUCT").eq(Entities.KbDocument::getSourceId, product.getId()));
                boolean onSale = product.getDeletedAt() == null && "ON_SALE".equals(product.getStatus());
                if (!onSale) {
                    if (doc != null && !"ARCHIVED".equals(doc.getStatus())) {
                        docMapper.update(null, Wrappers.<Entities.KbDocument>lambdaUpdate()
                                .eq(Entities.KbDocument::getId, doc.getId())
                                .set(Entities.KbDocument::getStatus, "ARCHIVED")
                                .set(Entities.KbDocument::getUpdatedAt, now));
                        archived++;
                    }
                    continue;
                }
                String content = productDocContent(product, cats);
                String hash = sha256(content);
                if (doc == null) {
                    doc = new Entities.KbDocument();
                    doc.setTitle(PiiMasker.truncate("商品资料：" + product.getName(), 150));
                    doc.setDocType("PRODUCT");
                    doc.setSourceType("PRODUCT");
                    doc.setSourceId(product.getId());
                    doc.setStatus("DRAFT");
                    doc.setCreatedAt(now);
                    doc.setUpdatedAt(now);
                    docMapper.insert(doc);
                }
                Entities.KbDocumentVersion active = doc.getActiveVersionId() == null ? null : versionMapper.selectById(doc.getActiveVersionId());
                if (active != null && hash.equals(active.getContentHash()) && active.getChunkCount() != null && active.getChunkCount() > 0
                        && props.getEmbeddingModel().equals(active.getEmbeddingModel())) {
                    if ("ARCHIVED".equals(doc.getStatus()) || doc.getDeletedAt() != null) {
                        docMapper.update(null, Wrappers.<Entities.KbDocument>lambdaUpdate()
                                .eq(Entities.KbDocument::getId, doc.getId())
                                .set(Entities.KbDocument::getStatus, "PUBLISHED")
                                .set(Entities.KbDocument::getDeletedAt, null)
                                .set(Entities.KbDocument::getUpdatedAt, now));
                        restored++;
                    }
                    skipped++;
                    continue;
                }
                Entities.KbDocumentVersion latest = versionMapper.selectOne(Wrappers.<Entities.KbDocumentVersion>lambdaQuery()
                        .eq(Entities.KbDocumentVersion::getDocumentId, doc.getId())
                        .orderByDesc(Entities.KbDocumentVersion::getVersionNo).last("LIMIT 1"));
                long versionId;
                if (latest != null && ("DRAFT".equals(latest.getStatus())
                        || ("FAILED".equals(latest.getStatus()) && hash.equals(latest.getContentHash())))) {
                    versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                            .eq(Entities.KbDocumentVersion::getId, latest.getId())
                            .set(Entities.KbDocumentVersion::getContent, content)
                            .set(Entities.KbDocumentVersion::getContentHash, hash)
                            .set(Entities.KbDocumentVersion::getStatus, "BUILDING")
                            .set(Entities.KbDocumentVersion::getErrorMessage, null)
                            .set(Entities.KbDocumentVersion::getUpdatedAt, now));
                    versionId = latest.getId();
                } else {
                    int nextNo = latest == null ? 1 : latest.getVersionNo() + 1;
                    Entities.KbDocumentVersion v = new Entities.KbDocumentVersion();
                    v.setDocumentId(doc.getId());
                    v.setVersionNo(nextNo);
                    v.setStatus("BUILDING");
                    v.setContent(content);
                    v.setContentHash(hash);
                    v.setChunkCount(0);
                    v.setCreatedBy(null);
                    v.setCreatedAt(now);
                    v.setUpdatedAt(now);
                    versionMapper.insert(v);
                    versionId = v.getId();
                }
                buildVersionOrMarkFailed(versionId);
                built++;
            } catch (Throwable e) {
                failed++;
                String msg = PiiMasker.truncate("productId=" + product.getId() + " " + errorCodeAndMessage(e), 300);
                failures.add(msg);
                if (failures.size() > 20) failures = new ArrayList<>(failures.subList(0, 20));
                log.error("商品资料同步失败 productId={}: {}", product.getId(), e.getMessage());
            }
        }
        try { vectorIndex.refresh(); } catch (Exception e) { log.error("同步后刷新向量索引失败", e); }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("processed", processed);
        result.put("built", built);
        result.put("skipped", skipped);
        result.put("restored", restored);
        result.put("archived", archived);
        result.put("failed", failed);
        result.put("failures", failures);
        return result;
    }

    /** 构建并激活版本；任一失败清理残留分块、版本置 FAILED，旧生效版本保持不变。 */
    public int buildVersionOrMarkFailed(Long versionId) {
        BUILD_LOCK.lock();
        try {
            for (int attempt = 0; ; attempt++) {
                try {
                    return build(versionId);
                } catch (DeadlockLoserDataAccessException deadlock) {
                    if (attempt >= 1) throw deadlock;
                    log.warn("知识库版本构建遇到死锁，准备重试 versionId={}", versionId);
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw deadlock;
                    }
                }
            }
        } catch (Throwable e) {
            String msg = PiiMasker.truncate(errorCodeAndMessage(e), 500);
            try {
                chunkMapper.delete(Wrappers.<Entities.KbChunk>lambdaQuery().eq(Entities.KbChunk::getVersionId, versionId));
                versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                        .eq(Entities.KbDocumentVersion::getId, versionId)
                        .eq(Entities.KbDocumentVersion::getStatus, "BUILDING")
                        .set(Entities.KbDocumentVersion::getStatus, "FAILED")
                        .set(Entities.KbDocumentVersion::getErrorMessage, msg)
                        .set(Entities.KbDocumentVersion::getUpdatedAt, LocalDateTime.now()));
            } catch (Exception ex) {
                log.error("标记知识库版本失败状态异常 versionId={}", versionId, ex);
            }
            if (e instanceof RuntimeException re) throw re;
            throw new IllegalStateException(msg, e);
        } finally {
            BUILD_LOCK.unlock();
        }
    }

    private int build(Long versionId) {
        Entities.KbDocumentVersion version = versionMapper.selectById(versionId);
        if (version == null) throw new IllegalStateException("KB_VERSION_NOT_FOUND: 版本不存在");
        if (!"BUILDING".equals(version.getStatus())) throw new IllegalStateException("KB_BUILD_STATE_INVALID: 版本不在构建中");
        Entities.KbDocument doc = docMapper.selectById(version.getDocumentId());
        if (doc == null) throw new IllegalStateException("KB_DOC_NOT_FOUND: 文档不存在");
        List<KbChunker.ChunkDraft> drafts = KbChunker.chunk(version.getContent(), doc.getTitle());
        if (drafts.isEmpty()) throw new IllegalStateException("KB_CHUNK_EMPTY: 文档内容无法切分为有效分块");
        int dim = props.getEmbeddingDim();
        List<float[]> vectors = new ArrayList<>();
        List<List<String>> batches = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i += 16) {
            List<String> batch = new ArrayList<>();
            for (int j = i; j < Math.min(drafts.size(), i + 16); j++) batch.add(drafts.get(j).content());
            batches.add(batch);
        }
        for (List<String> batch : batches) {
            vectors.addAll(aiClient.embed(batch));
        }
        if (vectors.size() != drafts.size()) {
            throw new BizException(HttpStatus.UNPROCESSABLE_ENTITY, "KB_EMBEDDING_INVALID", "嵌入返回数量与分块数量不一致");
        }
        Long productId = null, categoryId = null;
        if ("PRODUCT".equals(doc.getSourceType()) && doc.getSourceId() != null) {
            productId = doc.getSourceId();
            Entities.Product p = productMapper.selectById(productId);
            if (p != null) categoryId = p.getCategoryId();
        }
        final Long pidMeta = productId, catMeta = categoryId;
        LocalDateTime now = LocalDateTime.now();
        Integer count = tx.execute(status -> {
            Entities.KbDocument locked = docMapper.selectForUpdate(doc.getId());
            if (locked == null) throw new IllegalStateException("KB_DOC_NOT_FOUND: 文档不存在");
            chunkMapper.delete(Wrappers.<Entities.KbChunk>lambdaQuery().eq(Entities.KbChunk::getVersionId, versionId));
            for (int i = 0; i < drafts.size(); i++) {
                KbChunker.ChunkDraft d = drafts.get(i);
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("docType", doc.getDocType());
                meta.put("sourceType", doc.getSourceType());
                meta.put("productId", pidMeta);
                meta.put("categoryId", catMeta);
                meta.put("title", doc.getTitle());
                meta.put("titlePath", d.titlePath());
                Entities.KbChunk chunk = new Entities.KbChunk();
                chunk.setDocumentId(doc.getId());
                chunk.setVersionId(versionId);
                chunk.setChunkIndex(i);
                chunk.setContent(d.content());
                chunk.setMetadata(JsonUtils.toJson(meta));
                chunk.setEmbedding(AiClient.floatsToLittleEndian(vectors.get(i)));
                chunk.setEmbeddingDim(dim);
                chunk.setEmbeddingModel(props.getEmbeddingModel());
                chunk.setCreatedAt(now);
                chunkMapper.insert(chunk);
            }
            versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                    .eq(Entities.KbDocumentVersion::getDocumentId, doc.getId())
                    .eq(Entities.KbDocumentVersion::getStatus, "ACTIVE")
                    .ne(Entities.KbDocumentVersion::getId, versionId)
                    .set(Entities.KbDocumentVersion::getStatus, "SUPERSEDED")
                    .set(Entities.KbDocumentVersion::getUpdatedAt, now));
            versionMapper.update(null, Wrappers.<Entities.KbDocumentVersion>lambdaUpdate()
                    .eq(Entities.KbDocumentVersion::getId, versionId)
                    .set(Entities.KbDocumentVersion::getStatus, "ACTIVE")
                    .set(Entities.KbDocumentVersion::getChunkCount, drafts.size())
                    .set(Entities.KbDocumentVersion::getEmbeddingModel, props.getEmbeddingModel())
                    .set(Entities.KbDocumentVersion::getErrorMessage, null)
                    .set(Entities.KbDocumentVersion::getActivatedAt, now)
                    .set(Entities.KbDocumentVersion::getUpdatedAt, now));
            docMapper.update(null, Wrappers.<Entities.KbDocument>lambdaUpdate()
                    .eq(Entities.KbDocument::getId, doc.getId())
                    .set(Entities.KbDocument::getActiveVersionId, versionId)
                    .set(Entities.KbDocument::getStatus, "PUBLISHED")
                    .set(Entities.KbDocument::getDeletedAt, null)
                    .set(Entities.KbDocument::getUpdatedAt, now));
            return drafts.size();
        });
        try {
            vectorIndex.refresh();
        } catch (Exception e) {
            log.error("版本激活后刷新向量索引失败 versionId={}", versionId, e);
        }
        return count == null ? drafts.size() : count;
    }

    public static String errorCodeAndMessage(Throwable e) {
        if (e instanceof BizException b) return b.getCode() + ": " + b.getMessage();
        if (e instanceof AiClient.AiUpstreamException a) return a.getCode() + ": " + a.getMessage();
        String m = e.getMessage();
        if (m != null && (m.contains("SQL") || m.contains("###") || m.contains("java."))) {
            return "KB_BUILD_FAILED: 内部错误，请查看服务日志";
        }
        return (m == null || m.isBlank()) ? "KB_BUILD_FAILED: 知识库构建失败" : (m.contains(":") ? m : "KB_BUILD_FAILED: " + m);
    }

    public static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    public static String stripHtml(String text) {
        if (text == null) return "";
        String s = text.replaceAll("(?is)<script[^>]*>.*?</script>", " ");
        s = s.replaceAll("(?is)<style[^>]*>.*?</style>", " ");
        s = s.replaceAll("(?s)<[^>]+>", " ");
        s = s.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
        return s.trim();
    }

    public String productDocContent(Entities.Product p, Map<Long, Entities.ProductCategory> cats) {
        Entities.ProductCategory cat = cats.get(p.getCategoryId());
        Entities.ProductCategory parent = cat == null ? null : cats.get(cat.getParentId());
        String categoryPath = (parent == null ? "" : parent.getName() + " > ") + (cat == null ? "未分类" : cat.getName());
        List<String> tags = JsonUtils.parseList(p.getTags(), String.class);
        List<Map<String, String>> attrs;
        try {
            attrs = p.getAttributes() == null ? List.of() : JsonUtils.MAPPER.readValue(p.getAttributes(), new TypeReference<List<Map<String, String>>>() {});
        } catch (Exception e) {
            attrs = List.of();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("# 商品资料：").append(p.getName()).append("\n\n");
        sb.append("## 基本信息\n");
        sb.append("- 商品名称：").append(p.getName()).append('\n');
        sb.append("- 品牌：").append(p.getBrand() == null || p.getBrand().isBlank() ? "未提供" : p.getBrand()).append('\n');
        sb.append("- 所属分类：").append(categoryPath).append('\n');
        sb.append("- 副标题：").append(p.getSubtitle() == null || p.getSubtitle().isBlank() ? "无" : p.getSubtitle()).append('\n');
        sb.append("- 标签：").append(tags.isEmpty() ? "无" : String.join("、", tags)).append("\n\n");
        sb.append("## 商品属性\n");
        if (attrs.isEmpty()) {
            sb.append("暂无更多属性说明。\n\n");
        } else {
            for (Map<String, String> a : attrs) {
                sb.append("- ").append(a.get("name")).append("：").append(a.get("value")).append('\n');
            }
            sb.append('\n');
        }
        sb.append("## 商品详情\n");
        String desc = stripHtml(p.getDescription());
        sb.append(desc.isEmpty() ? "暂无详细描述。" : desc).append('\n');
        return sb.toString();
    }
}
