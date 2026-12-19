package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.ai.PiiMasker;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.DateUtils;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AiSessionService {
    private static final List<String> MODES = List.of("DIRECT", "RAG", "TOOL", "RAG_TOOL", "FALLBACK");

    private final AiSessionMapper sessionMapper;
    private final AiMessageMapper messageMapper;
    private final ServiceTicketMapper ticketMapper;

    public AiSessionService(AiSessionMapper sessionMapper, AiMessageMapper messageMapper, ServiceTicketMapper ticketMapper) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.ticketMapper = ticketMapper;
    }

    public Map<String, Object> create(Long userId, Dtos.AiSessionReq req) {
        String title = req == null || req.title() == null || req.title().isBlank() ? "新对话" : req.title().trim();
        if (title.length() > 60) throw BizException.validation("会话标题长度需为 1-60 字");
        Entities.AiSession s = new Entities.AiSession();
        s.setUserId(userId);
        s.setTitle(title);
        s.setMessageCount(0);
        LocalDateTime now = LocalDateTime.now();
        s.setCreatedAt(now);
        s.setUpdatedAt(now);
        sessionMapper.insert(s);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("title", s.getTitle());
        m.put("messageCount", 0);
        m.put("lastMessageAt", null);
        m.put("createdAt", s.getCreatedAt());
        return m;
    }

    public PageResult<Map<String, Object>> list(Long userId, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.AiSession> mp = new Page<>(p, s);
        IPage<Entities.AiSession> result = sessionMapper.selectPage(mp, Wrappers.<Entities.AiSession>lambdaQuery()
                .eq(Entities.AiSession::getUserId, userId).isNull(Entities.AiSession::getDeletedAt)
                .last("ORDER BY COALESCE(last_message_at, created_at) DESC, id DESC"));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.AiSession x : result.getRecords()) list.add(summary(x));
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    private Map<String, Object> summary(Entities.AiSession s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("title", s.getTitle());
        m.put("messageCount", s.getMessageCount());
        m.put("lastMessageAt", s.getLastMessageAt());
        m.put("createdAt", s.getCreatedAt());
        return m;
    }

    public Map<String, Object> messages(Long userId, Long sessionId, Long beforeId, Integer size) {
        Entities.AiSession session = ownSession(userId, sessionId);
        int sz = size == null ? 20 : size;
        if (sz < 1 || sz > 50) throw BizException.validation("size 需为 1-50");
        var qw = Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getSessionId, session.getId())
                .in(Entities.AiMessage::getRole, List.of("USER", "ASSISTANT"))
                .ne(Entities.AiMessage::getStatus, "SUPERSEDED")
                .lt(beforeId != null, Entities.AiMessage::getId, beforeId)
                .orderByDesc(Entities.AiMessage::getId).last("LIMIT " + (sz + 1));
        List<Entities.AiMessage> rows = new ArrayList<>(messageMapper.selectList(qw));
        boolean hasMore = rows.size() > sz;
        if (hasMore) rows = new ArrayList<>(rows.subList(0, sz));
        Long nextBeforeId = hasMore && !rows.isEmpty() ? rows.get(rows.size() - 1).getId() : null;
        Collections.reverse(rows);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.AiMessage m : rows) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", m.getId());
            x.put("role", m.getRole());
            x.put("content", m.getContent());
            x.put("status", m.getStatus());
            x.put("answerMode", m.getAnswerMode());
            x.put("citations", parseList(m.getCitations()));
            x.put("products", parseList(m.getProducts()));
            x.put("feedback", m.getFeedback());
            x.put("feedbackReason", m.getFeedbackReason());
            x.put("errorCode", m.getErrorCode());
            x.put("model", m.getModel());
            x.put("createdAt", m.getCreatedAt());
            list.add(x);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", list);
        result.put("hasMore", hasMore);
        result.put("nextBeforeId", nextBeforeId);
        return result;
    }

    public Map<String, Object> rename(Long userId, Long sessionId, Dtos.AiSessionReq req) {
        if (req == null || req.title() == null || req.title().trim().isEmpty() || req.title().trim().length() > 60) {
            throw BizException.validation("会话标题长度需为 1-60 字");
        }
        Entities.AiSession session = ownSession(userId, sessionId);
        session.setTitle(req.title().trim());
        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.updateById(session);
        return summary(sessionMapper.selectById(sessionId));
    }

    @Transactional
    public void delete(Long userId, Long sessionId) {
        Entities.AiSession session = ownSession(userId, sessionId);
        Long streaming = messageMapper.selectCount(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getSessionId, sessionId).eq(Entities.AiMessage::getStatus, "STREAMING"));
        if (streaming != null && streaming > 0) throw BizException.conflict("AI_STREAM_IN_PROGRESS", "会话正在生成回答，暂不可删除");
        sessionMapper.update(null, Wrappers.<Entities.AiSession>lambdaUpdate()
                .eq(Entities.AiSession::getId, session.getId())
                .set(Entities.AiSession::getDeletedAt, LocalDateTime.now())
                .set(Entities.AiSession::getUpdatedAt, LocalDateTime.now()));
    }

    public Map<String, Object> feedback(Long userId, Long messageId, Dtos.AiFeedbackReq req) {
        Entities.AiMessage msg = messageMapper.selectById(messageId);
        if (msg == null || !userId.equals(msg.getUserId()) || !"ASSISTANT".equals(msg.getRole())
                || !Set.of("COMPLETED", "STOPPED").contains(msg.getStatus())) {
            throw BizException.conflict("AI_MESSAGE_FEEDBACK_NOT_ALLOWED", "仅可对本人已完成或已停止的助手回答提交反馈");
        }
        String type = req.type() == null ? "" : req.type().trim();
        if (!Set.of("UP", "DOWN", "NONE").contains(type)) throw BizException.validation("反馈类型只能为 UP、DOWN 或 NONE");
        String reason = req.reason() == null ? null : req.reason().trim();
        if (reason != null && reason.length() > 300) throw BizException.validation("反馈原因不能超过 300 字");
        String feedback = "NONE".equals(type) ? null : type;
        String feedbackReason = "NONE".equals(type) || reason == null || reason.isEmpty() ? null : reason;
        messageMapper.update(null, Wrappers.<Entities.AiMessage>lambdaUpdate()
                .eq(Entities.AiMessage::getId, messageId)
                .set(Entities.AiMessage::getFeedback, feedback)
                .set(Entities.AiMessage::getFeedbackReason, feedbackReason)
                .set(Entities.AiMessage::getUpdatedAt, LocalDateTime.now()));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("messageId", messageId);
        result.put("feedback", feedback);
        result.put("feedbackReason", feedbackReason);
        return result;
    }

    private Entities.AiSession ownSession(Long userId, Long sessionId) {
        Entities.AiSession s = sessionMapper.selectOne(Wrappers.<Entities.AiSession>lambdaQuery()
                .eq(Entities.AiSession::getId, sessionId).eq(Entities.AiSession::getUserId, userId).isNull(Entities.AiSession::getDeletedAt));
        if (s == null) throw BizException.notFound("会话不存在");
        return s;
    }

    private List<Map<String, Object>> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return JsonUtils.MAPPER.readValue(json, JsonUtils.MAPPER.getTypeFactory().constructCollectionType(List.class, Map.class));
        } catch (Exception e) {
            return List.of();
        }
    }

    public Map<String, Object> dashboard(String from, String to) {
        DateUtils.DateRange range = DateUtils.range(from, to);
        LocalDateTime start = range.start(), end = range.endExclusive();
        long sessionCount = messageMapper.countAiSessionsInRange(start, end);
        Long userMessages = messageMapper.selectCount(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getRole, "USER").ge(Entities.AiMessage::getCreatedAt, start).lt(Entities.AiMessage::getCreatedAt, end));
        List<Entities.AiMessage> answers = messageMapper.selectList(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getRole, "ASSISTANT").in(Entities.AiMessage::getStatus, List.of("COMPLETED", "STOPPED"))
                .ge(Entities.AiMessage::getCreatedAt, start).lt(Entities.AiMessage::getCreatedAt, end));
        Long failed = messageMapper.selectCount(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getRole, "ASSISTANT").eq(Entities.AiMessage::getStatus, "FAILED")
                .ge(Entities.AiMessage::getCreatedAt, start).lt(Entities.AiMessage::getCreatedAt, end));
        long answerCount = answers.size();
        long fallbackCount = 0, upCount = 0, downCount = 0;
        long promptTokens = 0, completionTokens = 0;
        double latencySum = 0; long latencyN = 0;
        List<Integer> firstTokens = new ArrayList<>();
        Map<String, Long> modeDist = new LinkedHashMap<>();
        for (String mode : MODES) modeDist.put(mode, 0L);
        for (Entities.AiMessage a : answers) {
            if ("FALLBACK".equals(a.getAnswerMode())) fallbackCount++;
            if ("UP".equals(a.getFeedback())) upCount++;
            if ("DOWN".equals(a.getFeedback())) downCount++;
            if (a.getPromptTokens() != null) promptTokens += a.getPromptTokens();
            if (a.getCompletionTokens() != null) completionTokens += a.getCompletionTokens();
            if (a.getLatencyMs() != null) { latencySum += a.getLatencyMs(); latencyN++; }
            if (a.getFirstTokenMs() != null) firstTokens.add(a.getFirstTokenMs());
            if (a.getAnswerMode() != null) modeDist.merge(a.getAnswerMode(), 1L, Long::sum);
        }
        Long tickets = ticketMapper.selectCount(Wrappers.<Entities.ServiceTicket>lambdaQuery()
                .eq(Entities.ServiceTicket::getSource, "AI").ge(Entities.ServiceTicket::getCreatedAt, start).lt(Entities.ServiceTicket::getCreatedAt, end));
        long ticketCount = tickets == null ? 0 : tickets;
        Collections.sort(firstTokens);
        Integer p50 = percentile(firstTokens, 0.50);
        Integer p95 = percentile(firstTokens, 0.95);

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("sessionCount", sessionCount);
        overview.put("userMessageCount", userMessages == null ? 0 : userMessages);
        overview.put("answerCount", answerCount);
        overview.put("failedCount", failed == null ? 0 : failed);
        overview.put("fallbackRate", DateUtils.ratio(fallbackCount, answerCount));
        overview.put("downRate", DateUtils.ratio(downCount, answerCount));
        overview.put("upCount", upCount);
        overview.put("downCount", downCount);
        overview.put("ticketCount", ticketCount);
        overview.put("ticketConversionRate", DateUtils.ratio(ticketCount, sessionCount));
        overview.put("firstTokenMsP50", p50);
        overview.put("firstTokenMsP95", p95);
        overview.put("avgLatencyMs", latencyN > 0 ? Math.round(latencySum / latencyN) : null);
        overview.put("promptTokens", promptTokens);
        overview.put("completionTokens", completionTokens);

        List<Map<String, Object>> dist = new ArrayList<>();
        for (Map.Entry<String, Long> e : modeDist.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("mode", e.getKey());
            m.put("count", e.getValue());
            dist.add(m);
        }
        Map<String, long[]> byDay = new HashMap<>();
        for (Entities.AiMessage a : answers) {
            String d = a.getCreatedAt().toLocalDate().toString();
            long[] arr = byDay.computeIfAbsent(d, k -> new long[3]);
            arr[0]++;
            if ("DOWN".equals(a.getFeedback())) arr[1]++;
            if ("FALLBACK".equals(a.getAnswerMode())) arr[2]++;
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        for (LocalDate d = range.from(); !d.isAfter(range.to()); d = d.plusDays(1)) {
            long[] arr = byDay.getOrDefault(d.toString(), new long[3]);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", d.toString());
            m.put("answerCount", arr[0]);
            m.put("downCount", arr[1]);
            m.put("fallbackCount", arr[2]);
            trend.add(m);
        }
        Map<String, Object> rangeMap = new LinkedHashMap<>();
        rangeMap.put("from", range.from().toString());
        rangeMap.put("to", range.to().toString());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("range", rangeMap);
        result.put("overview", overview);
        result.put("answerModeDistribution", dist);
        result.put("trend", trend);
        return result;
    }

    private Integer percentile(List<Integer> sorted, double q) {
        if (sorted.isEmpty()) return null;
        int idx = (int) Math.ceil(q * sorted.size()) - 1;
        idx = Math.max(0, Math.min(sorted.size() - 1, idx));
        return sorted.get(idx);
    }

    public PageResult<Map<String, Object>> qualityCases(String from, String to, String type, Integer page, Integer size) {
        DateUtils.DateRange range = DateUtils.range(from, to);
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        String t = type == null || type.isBlank() ? null : type.trim();
        if (t != null && !Set.of("DOWN", "FALLBACK", "FAILED").contains(t)) throw BizException.validation("type 只能为 DOWN、FALLBACK 或 FAILED");
        var qw = Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getRole, "ASSISTANT")
                .ge(Entities.AiMessage::getCreatedAt, range.start()).lt(Entities.AiMessage::getCreatedAt, range.endExclusive());
        if ("DOWN".equals(t)) qw.eq(Entities.AiMessage::getFeedback, "DOWN");
        else if ("FALLBACK".equals(t)) qw.eq(Entities.AiMessage::getAnswerMode, "FALLBACK");
        else if ("FAILED".equals(t)) qw.eq(Entities.AiMessage::getStatus, "FAILED");
        else qw.and(w -> w.eq(Entities.AiMessage::getFeedback, "DOWN").or().eq(Entities.AiMessage::getAnswerMode, "FALLBACK").or().eq(Entities.AiMessage::getStatus, "FAILED"));
        qw.orderByDesc(Entities.AiMessage::getCreatedAt).orderByDesc(Entities.AiMessage::getId);
        Page<Entities.AiMessage> mp = new Page<>(p, s);
        IPage<Entities.AiMessage> result = messageMapper.selectPage(mp, qw);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.AiMessage a : result.getRecords()) {
            Entities.AiMessage q = messageMapper.selectOne(Wrappers.<Entities.AiMessage>lambdaQuery()
                    .eq(Entities.AiMessage::getSessionId, a.getSessionId()).eq(Entities.AiMessage::getRole, "USER")
                    .lt(Entities.AiMessage::getId, a.getId()).orderByDesc(Entities.AiMessage::getId).last("LIMIT 1"));
            List<Map<String, Object>> traces = parseList(a.getToolTraces());
            List<String> traceSummary = new ArrayList<>();
            for (Map<String, Object> tr : traces) {
                traceSummary.add(tr.get("name") + ":" + tr.get("status") + "(" + tr.get("elapsedMs") + "ms)");
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("messageId", a.getId());
            m.put("sessionId", a.getSessionId());
            m.put("userId", a.getUserId());
            m.put("maskedQuestion", q == null ? "" : PiiMasker.mask(q.getContent()));
            m.put("answer", PiiMasker.mask(a.getContent()));
            m.put("answerMode", a.getAnswerMode());
            m.put("status", a.getStatus());
            m.put("errorCode", a.getErrorCode());
            m.put("feedback", a.getFeedback());
            m.put("feedbackReason", a.getFeedbackReason());
            m.put("citations", parseList(a.getCitations()));
            m.put("toolTracesSummary", traceSummary);
            m.put("firstTokenMs", a.getFirstTokenMs());
            m.put("latencyMs", a.getLatencyMs());
            m.put("createdAt", a.getCreatedAt());
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }
}
