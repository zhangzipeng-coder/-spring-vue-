package com.shiguang.mall.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.config.AiProperties;
import com.shiguang.mall.mapper.KbChunkMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RAG 查询构造、关键词 + 向量混合召回、RRF 融合、上下文裁剪与引用解析。
 */
@Service
public class RagService {
    private static final Logger log = LoggerFactory.getLogger(RagService.class);
    private static final Pattern CITATION = Pattern.compile("\\[(\\d+)]");
    private static final List<String> REFERENCE_WORDS = List.of("它", "这个", "那个", "这款", "那款", "呢", "还有吗", "刚才", "上面");
    private static final Set<String> STOP_WORDS = Set.of("请问", "一下", "什么", "怎么", "如何", "是否", "可以", "需要", "多久", "还有", "这个", "那个", "我们", "你们", "你好", "您好", "的", "了", "吗", "呢", "吧", "啊", "是", "有");
    public static final AtomicLong INVALID_CITATION_COUNT = new AtomicLong();

    private final KbChunkMapper chunkMapper;
    private final VectorIndexService vectorIndex;
    private final AiClient aiClient;
    private final AiProperties props;

    public RagService(KbChunkMapper chunkMapper, VectorIndexService vectorIndex, AiClient aiClient, AiProperties props) {
        this.chunkMapper = chunkMapper;
        this.vectorIndex = vectorIndex;
        this.aiClient = aiClient;
        this.props = props;
    }

    public record RagSnippet(int index, long docId, long versionId, long chunkId, String title, String content, String snippet) {}

    public record RagResult(List<RagSnippet> snippets, String contextText) {}

    public String buildQuery(String currentMessage, String previousUserMessage) {
        String cur = currentMessage == null ? "" : currentMessage.trim();
        if (cur.length() <= 20 && previousUserMessage != null && !previousUserMessage.isBlank()) {
            boolean hasRef = false;
            for (String w : REFERENCE_WORDS) {
                if (cur.contains(w)) { hasRef = true; break; }
            }
            if (hasRef) cur = previousUserMessage.trim() + " " + cur;
        }
        if (cur.length() > 200) cur = cur.substring(0, 200);
        return cur.trim();
    }

    public boolean keywordEligible(String query) {
        if (query == null) return false;
        String trimmed = query.trim();
        if (trimmed.codePointCount(0, trimmed.length()) < 2) return false;
        boolean hasWordChar = false;
        for (int i = 0; i < trimmed.length(); ) {
            int cp = trimmed.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isLetterOrDigit(cp)) { hasWordChar = true; break; }
        }
        if (!hasWordChar) return false;
        String rest = trimmed;
        for (String sw : STOP_WORDS) rest = rest.replace(sw, "");
        rest = rest.replaceAll("[\\p{Punct}\\s，。！？、；：“”‘’（）【】《》…—～]", "");
        return !rest.isEmpty();
    }

    public RagResult retrieve(String currentMessage, String previousUserMessage) {
        String query = buildQuery(currentMessage, previousUserMessage);
        if (query.isEmpty()) return new RagResult(List.of(), "");
        List<Map<String, Object>> keywordRows = List.of();
        if (keywordEligible(query)) {
            try {
                keywordRows = chunkMapper.keywordSearch(query);
            } catch (Exception e) {
                log.warn("知识库关键词召回失败，继续走向量召回: {}", e.getMessage());
                keywordRows = List.of();
            }
        }
        List<VectorIndexService.ScoredEntry> vectorHits = List.of();
        if (aiClient.isConfigured() && vectorIndex.size() > 0) {
            try {
                List<float[]> vecs = aiClient.embed(List.of(query));
                double[] qv = new double[vecs.get(0).length];
                for (int i = 0; i < qv.length; i++) qv[i] = vecs.get(0)[i];
                vectorHits = vectorIndex.search(qv, props.getRagMinVectorScore(), 20);
            } catch (Exception e) {
                log.warn("知识库向量召回失败，降级为关键词召回: {}", e.getMessage());
                vectorHits = List.of();
            }
        }
        Map<Long, Fusion> fused = new LinkedHashMap<>();
        int rank = 0;
        for (Map<String, Object> row : keywordRows) {
            rank++;
            long chunkId = ((Number) row.get("chunkId")).longValue();
            Fusion f = fused.computeIfAbsent(chunkId, k -> new Fusion());
            f.chunkId = chunkId;
            f.docId = ((Number) row.get("docId")).longValue();
            f.versionId = ((Number) row.get("versionId")).longValue();
            f.title = String.valueOf(row.get("title"));
            f.content = String.valueOf(row.get("content"));
            f.metadata = parseMeta(row.get("metadata"));
            f.rrf += 1.0 / (60 + rank);
            f.keywordRank = rank;
        }
        rank = 0;
        for (VectorIndexService.ScoredEntry hit : vectorHits) {
            rank++;
            VectorIndexService.IndexEntry e = hit.entry();
            Fusion f = fused.computeIfAbsent(e.chunkId(), k -> new Fusion());
            f.chunkId = e.chunkId();
            f.docId = e.docId();
            f.versionId = e.versionId();
            f.title = e.title();
            f.content = e.content();
            f.metadata = e.metadata();
            f.rrf += 1.0 / (60 + rank);
            f.vectorScore = hit.score();
            f.vectorRank = rank;
        }
        List<Fusion> list = new ArrayList<>(fused.values());
        list.sort((a, b) -> {
            int c = Double.compare(b.rrf, a.rrf);
            if (c != 0) return c;
            c = Double.compare(b.vectorScore, a.vectorScore);
            if (c != 0) return c;
            return Long.compare(a.chunkId, b.chunkId);
        });
        int topK = props.getRagTopK();
        int maxChars = props.getRagMaxContextChars();
        List<RagSnippet> snippets = new ArrayList<>();
        StringBuilder ctx = new StringBuilder();
        int index = 0;
        for (Fusion f : list) {
            if (index >= topK) break;
            String body = f.content == null ? "" : f.content;
            if (body.length() > 800) body = body.substring(0, 800) + "（片段已截断）";
            String titlePath = String.valueOf(f.metadata.getOrDefault("titlePath", ""));
            String head = titlePath.isBlank() || titlePath.equals(f.title) ? f.title : (titlePath.startsWith(f.title) ? titlePath : f.title + " > " + titlePath);
            String block = "[" + (index + 1) + "] " + head + "\n" + body + "\n\n";
            if (ctx.length() + block.length() > maxChars && ctx.length() > 0) break;
            index++;
            if (ctx.length() + block.length() > maxChars) ctx.append(block, 0, Math.max(0, maxChars - ctx.length()));
            else ctx.append(block);
            String original = f.content == null ? "" : f.content;
            String snippet = original.length() > 120 ? original.substring(0, 120) : original;
            snippets.add(new RagSnippet(index, f.docId, f.versionId, f.chunkId, f.title, original, snippet));
        }
        return new RagResult(snippets, ctx.toString().trim());
    }

    private Map<String, Object> parseMeta(Object raw) {
        if (raw == null) return Map.of();
        try {
            return JsonUtils.MAPPER.readValue(String.valueOf(raw), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private static final class Fusion {
        long chunkId, docId, versionId;
        String title, content;
        Map<String, Object> metadata = Map.of();
        double rrf;
        double vectorScore;
        int keywordRank = Integer.MAX_VALUE;
        int vectorRank = Integer.MAX_VALUE;
    }

    /** 仅返回正文实际引用且编号合法的片段，按首次出现顺序去重；越界引用记录计数。 */
    public static List<Map<String, Object>> parseCitations(String answer, List<RagSnippet> snippets) {
        Map<Integer, RagSnippet> valid = new HashMap<>();
        if (snippets != null) for (RagSnippet s : snippets) valid.put(s.index(), s);
        List<Map<String, Object>> result = new ArrayList<>();
        if (answer == null || snippets == null || snippets.isEmpty()) return result;
        Matcher m = CITATION.matcher(answer);
        Set<Integer> seen = new LinkedHashSet<>();
        while (m.find()) {
            int idx;
            try { idx = Integer.parseInt(m.group(1)); } catch (Exception e) { continue; }
            if (!valid.containsKey(idx)) {
                long count = INVALID_CITATION_COUNT.incrementAndGet();
                log.warn("AI_INVALID_CITATION count={} index={}", count, idx);
                continue;
            }
            seen.add(idx);
        }
        for (Integer idx : seen) {
            RagSnippet s = valid.get(idx);
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("index", s.index());
            c.put("docId", s.docId());
            c.put("versionId", s.versionId());
            c.put("chunkId", s.chunkId());
            c.put("title", s.title());
            c.put("snippet", s.snippet());
            result.add(c);
        }
        return result;
    }
}
