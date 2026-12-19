package com.shiguang.mall.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.config.AiProperties;
import com.shiguang.mall.mapper.KbChunkMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 进程内向量索引：启动、发布、回滚、归档后从数据库重建，仅加载已发布文档的 ACTIVE 版本分块。
 */
@Service
public class VectorIndexService {
    private static final Logger log = LoggerFactory.getLogger(VectorIndexService.class);

    private final KbChunkMapper chunkMapper;
    private final AiProperties props;
    private volatile List<IndexEntry> entries = List.of();
    private volatile boolean ready = false;

    public VectorIndexService(KbChunkMapper chunkMapper, AiProperties props) {
        this.chunkMapper = chunkMapper;
        this.props = props;
    }

    public record IndexEntry(long chunkId, long docId, long versionId, String docType, String title, String content,
                             Map<String, Object> metadata, double[] normalizedVector) {}

    public record ScoredEntry(IndexEntry entry, double score) {}

    public synchronized void refresh() {
        try {
            List<Map<String, Object>> rows = chunkMapper.selectIndexableChunks(props.getEmbeddingModel());
            List<IndexEntry> loaded = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                Object blob = row.get("embedding");
                if (!(blob instanceof byte[] bytes) || bytes.length != props.getEmbeddingDim() * 4) continue;
                float[] fv = AiClient.littleEndianToFloats(bytes, props.getEmbeddingDim());
                double[] dv = new double[fv.length];
                double norm = 0;
                for (int i = 0; i < fv.length; i++) {
                    dv[i] = fv[i];
                    norm += dv[i] * dv[i];
                }
                norm = Math.sqrt(norm);
                if (norm <= 0) continue;
                for (int i = 0; i < dv.length; i++) dv[i] /= norm;
                Map<String, Object> meta = row.get("metadata") == null ? Map.of()
                        : JsonUtils.parse(String.valueOf(row.get("metadata")), new TypeReference<Map<String, Object>>() {});
                loaded.add(new IndexEntry(
                        ((Number) row.get("chunkId")).longValue(),
                        ((Number) row.get("docId")).longValue(),
                        ((Number) row.get("versionId")).longValue(),
                        String.valueOf(row.get("docType")),
                        String.valueOf(row.get("title")),
                        String.valueOf(row.get("content")),
                        meta == null ? Map.of() : meta,
                        dv));
            }
            this.entries = List.copyOf(loaded);
            this.ready = true;
            log.info("向量索引已重建，分块数={} model={}", loaded.size(), props.getEmbeddingModel());
        } catch (Exception e) {
            this.entries = List.of();
            this.ready = false;
            log.error("重建向量索引失败，向量召回降级为不可用", e);
        }
    }

    public boolean isReady() {
        return ready;
    }

    public int size() {
        return entries.size();
    }

    public List<ScoredEntry> search(double[] queryVector, double minScore, int topK) {
        List<IndexEntry> snapshot = entries;
        if (snapshot.isEmpty() || queryVector == null || queryVector.length == 0) return List.of();
        double norm = 0;
        for (double v : queryVector) norm += v * v;
        norm = Math.sqrt(norm);
        if (norm <= 0) return List.of();
        double[] q = new double[queryVector.length];
        for (int i = 0; i < q.length; i++) q[i] = queryVector[i] / norm;
        List<ScoredEntry> matched = new ArrayList<>();
        for (IndexEntry e : snapshot) {
            if (e.normalizedVector().length != q.length) continue;
            double dot = 0;
            double[] ev = e.normalizedVector();
            for (int i = 0; i < q.length; i++) dot += q[i] * ev[i];
            if (dot >= minScore) matched.add(new ScoredEntry(e, dot));
        }
        matched.sort((a, b) -> {
            int c = Double.compare(b.score(), a.score());
            return c != 0 ? c : Long.compare(a.entry().chunkId(), b.entry().chunkId());
        });
        return matched.size() > topK ? new ArrayList<>(matched.subList(0, topK)) : matched;
    }

    public void clear() {
        this.entries = List.of();
    }
}
