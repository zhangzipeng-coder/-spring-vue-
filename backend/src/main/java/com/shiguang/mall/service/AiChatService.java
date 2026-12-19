package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.ai.AiClient;
import com.shiguang.mall.ai.AiPrompts;
import com.shiguang.mall.ai.PiiMasker;
import com.shiguang.mall.ai.RagService;
import com.shiguang.mall.ai.SseWriter;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.RateLimiterService;
import com.shiguang.mall.config.AiProperties;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.AiMessageMapper;
import com.shiguang.mall.mapper.AiSessionMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.OutputStream;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

@Service
public class AiChatService {
    private static final Logger log = LoggerFactory.getLogger(AiChatService.class);
    private static final Object STREAM_LOCK = new Object();
    private static final Pattern REALTIME = Pattern.compile("(库存|现货|有货|还有货|多少钱|售价|价格是多少|我的订单|订单号|到哪了|物流|运单|发货了吗|订单状态|销量|评分)");
    private static final Pattern PRODUCT_REALTIME = Pattern.compile("(库存|现货|有货|还有货|多少钱|售价|价钱|价格(?:是|为|多少|怎么样|如何|贵不贵)|销量|评分)");
    private static final Pattern ORDER_INTENT = Pattern.compile("(我的订单|订单号|到哪了|物流|运单|发货了吗|订单状态)");
    private static final Pattern HANDOFF_INTENT = Pattern.compile("(转人工|转接人工|找人工|接人工|要人工|需要人工|人工客服处理|人工处理|人工协助|(我要|帮我|申请|要求).{0,4}投诉|投诉.{0,4}(商家|客服|订单|商品|问题))");
    /** 工单草稿尚未经用户确认时，模型不得声称已记录/提交/受理/处理 */
    private static final Pattern TICKET_CLAIM = Pattern.compile("已(?:为您|帮您|经)?(?:记录|提交|受理|处理|登记|创建|反馈|立案|安排)|工单(?:已|已经)?(?:创建|提交|受理|处理|登记|生成完成)|已经?(?:为您|帮您)?(?:记录|提交|受理|处理|创建|登记)|人工客服将(?:在|于)?[^。！!？?\\n]{0,15}(?:回复|联系|处理)");

    private final AiClient aiClient;
    private final AiProperties props;
    private final AiSessionMapper sessionMapper;
    private final AiMessageMapper messageMapper;
    private final RagService ragService;
    private final AiToolService toolService;
    private final AiSummaryService summaryService;
    private final RateLimiterService rateLimiterService;
    private final TransactionTemplate tx;
    @Qualifier("heartbeatScheduler")
    private final ScheduledExecutorService heartbeatScheduler;

    private final Set<Long> activeSessions = new HashSet<>();
    private final Map<Long, Integer> activeUsers = new HashMap<>();
    private final ExecutorService toolExecutor;

    public AiChatService(AiClient aiClient, AiProperties props, AiSessionMapper sessionMapper, AiMessageMapper messageMapper,
                         RagService ragService, AiToolService toolService, AiSummaryService summaryService,
                         RateLimiterService rateLimiterService, TransactionTemplate tx,
                         @Qualifier("heartbeatScheduler") ScheduledExecutorService heartbeatScheduler) {
        this.aiClient = aiClient;
        this.props = props;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.ragService = ragService;
        this.toolService = toolService;
        this.summaryService = summaryService;
        this.rateLimiterService = rateLimiterService;
        this.tx = tx;
        this.heartbeatScheduler = heartbeatScheduler;
        AtomicInteger seq = new AtomicInteger();
        this.toolExecutor = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "ai-tool-" + seq.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
    }

    @PreDestroy
    public void shutdown() {
        toolExecutor.shutdownNow();
    }

    private static class PersistException extends RuntimeException {}
    private static class StreamReservation {}

    private void reserve(Long userId, Long sessionId) {
        synchronized (STREAM_LOCK) {
            if (activeSessions.contains(sessionId)) throw BizException.conflict("AI_STREAM_IN_PROGRESS", "当前会话正在生成回答，请稍候");
            Long dbStreaming = messageMapper.selectCount(Wrappers.<Entities.AiMessage>lambdaQuery()
                    .eq(Entities.AiMessage::getSessionId, sessionId).eq(Entities.AiMessage::getStatus, "STREAMING"));
            if (dbStreaming != null && dbStreaming > 0) throw BizException.conflict("AI_STREAM_IN_PROGRESS", "当前会话正在生成回答，请稍候");
            int userActive = activeUsers.getOrDefault(userId, 0);
            if (userActive >= props.getMaxConcurrentStreams()) {
                throw BizException.tooMany("AI_STREAM_LIMIT", "同时进行的 AI 回答数量已达上限，请等待当前回答完成", 10);
            }
            activeSessions.add(sessionId);
            activeUsers.merge(userId, 1, Integer::sum);
        }
    }

    private void release(Long userId, Long sessionId) {
        synchronized (STREAM_LOCK) {
            activeSessions.remove(sessionId);
            activeUsers.computeIfPresent(userId, (k, v) -> v <= 1 ? null : v - 1);
        }
    }

    private void checkRate(Long userId) {
        String minKey = "ai:min:" + userId;
        if (!rateLimiterService.tryAcquire(minKey, props.getRatePerMinute(), Duration.ofMinutes(1))) {
            throw BizException.tooMany("AI_RATE_LIMITED", "AI 请求过于频繁，请稍后再试", rateLimiterService.retryAfterSeconds(minKey, Duration.ofMinutes(1)));
        }
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Long used = messageMapper.selectCount(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getUserId, userId).eq(Entities.AiMessage::getRole, "USER")
                .ge(Entities.AiMessage::getCreatedAt, todayStart).lt(Entities.AiMessage::getCreatedAt, todayStart.plusDays(1)));
        if (used != null && used >= props.getRatePerDay()) {
            long retry = Math.max(1, Duration.between(LocalDateTime.now(), todayStart.plusDays(1)).getSeconds());
            throw BizException.tooMany("AI_RATE_LIMITED", "今日 AI 提问次数已达上限（" + props.getRatePerDay() + " 次），请明天再试", retry);
        }
    }

    public ResponseEntity<StreamingResponseBody> streamMessage(Long userId, Long sessionId, Dtos.AiStreamReq req) {
        aiClient.requireConfigured();
        Entities.AiSession session = sessionMapper.selectOne(Wrappers.<Entities.AiSession>lambdaQuery()
                .eq(Entities.AiSession::getId, sessionId).eq(Entities.AiSession::getUserId, userId).isNull(Entities.AiSession::getDeletedAt));
        if (session == null) throw BizException.notFound("会话不存在");
        Long dup = messageMapper.selectCount(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getSessionId, sessionId).eq(Entities.AiMessage::getClientMessageId, req.clientMessageId()));
        if (dup != null && dup > 0) throw BizException.conflict("AI_DUPLICATE_MESSAGE", "该消息已发送过，请勿重复提交");
        String content = req.content();
        if (content == null || content.isEmpty() || content.length() > 2000) throw BizException.validation("消息长度需为 1-2000 字");
        checkRate(userId);
        reserve(userId, sessionId);
        final Long[] ids;
        try {
            ids = tx.execute(status -> {
                LocalDateTime now = LocalDateTime.now();
                Entities.AiMessage userMsg = new Entities.AiMessage();
                userMsg.setSessionId(sessionId);
                userMsg.setUserId(userId);
                userMsg.setRole("USER");
                userMsg.setContent(content);
                userMsg.setStatus("COMPLETED");
                userMsg.setClientMessageId(req.clientMessageId());
                userMsg.setCreatedAt(now);
                userMsg.setUpdatedAt(now);
                messageMapper.insert(userMsg);
                Entities.AiMessage assistant = new Entities.AiMessage();
                assistant.setSessionId(sessionId);
                assistant.setUserId(userId);
                assistant.setRole("ASSISTANT");
                assistant.setContent("");
                assistant.setStatus("STREAMING");
                assistant.setCreatedAt(now);
                assistant.setUpdatedAt(now);
                messageMapper.insert(assistant);
                var upd = Wrappers.<Entities.AiSession>lambdaUpdate().eq(Entities.AiSession::getId, sessionId)
                        .setSql("message_count = message_count + 2")
                        .set(Entities.AiSession::getLastMessageAt, now)
                        .set(Entities.AiSession::getUpdatedAt, now);
                if ("新对话".equals(session.getTitle()) && (session.getMessageCount() == null || session.getMessageCount() == 0)) {
                    upd.set(Entities.AiSession::getTitle, autoTitle(content));
                }
                sessionMapper.update(null, upd);
                return new Long[]{userMsg.getId(), assistant.getId()};
            });
        } catch (DuplicateKeyException e) {
            release(userId, sessionId);
            throw BizException.conflict("AI_DUPLICATE_MESSAGE", "该消息已发送过，请勿重复提交");
        } catch (RuntimeException e) {
            release(userId, sessionId);
            throw e;
        }
        return buildSse(userId, sessionId, ids[0], ids[1], content, false);
    }

    public ResponseEntity<StreamingResponseBody> regenerate(Long userId, Long messageId) {
        aiClient.requireConfigured();
        Entities.AiMessage target = messageMapper.selectById(messageId);
        if (target == null || !userId.equals(target.getUserId())) throw BizException.notFound("消息不存在");
        Entities.AiSession session = sessionMapper.selectById(target.getSessionId());
        if (session == null || !userId.equals(session.getUserId()) || session.getDeletedAt() != null) throw BizException.notFound("消息不存在");
        if (!"ASSISTANT".equals(target.getRole()) || !Set.of("COMPLETED", "STOPPED", "FAILED").contains(target.getStatus())) {
            throw BizException.conflict("AI_MESSAGE_NOT_LATEST", "仅最新的已完成/已停止/失败回答可以重新生成");
        }
        Entities.AiMessage latest = messageMapper.selectOne(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getSessionId, session.getId()).eq(Entities.AiMessage::getRole, "ASSISTANT")
                .notIn(Entities.AiMessage::getStatus, List.of("SUPERSEDED", "STREAMING"))
                .orderByDesc(Entities.AiMessage::getId).last("LIMIT 1"));
        if (latest == null || !latest.getId().equals(messageId)) {
            throw BizException.conflict("AI_MESSAGE_NOT_LATEST", "仅当前会话最后一条可见助手回答可以重新生成");
        }
        Entities.AiMessage preceding = messageMapper.selectOne(Wrappers.<Entities.AiMessage>lambdaQuery()
                .eq(Entities.AiMessage::getSessionId, session.getId()).lt(Entities.AiMessage::getId, target.getId())
                .ne(Entities.AiMessage::getStatus, "SUPERSEDED").orderByDesc(Entities.AiMessage::getId).last("LIMIT 1"));
        if (preceding == null || !"USER".equals(preceding.getRole())) {
            throw BizException.conflict("AI_REGENERATE_NOT_ALLOWED", "找不到可重新生成的原用户问题");
        }
        String minKey = "ai:min:" + userId;
        if (!rateLimiterService.tryAcquire(minKey, props.getRatePerMinute(), Duration.ofMinutes(1))) {
            throw BizException.tooMany("AI_RATE_LIMITED", "AI 请求过于频繁，请稍后再试", rateLimiterService.retryAfterSeconds(minKey, Duration.ofMinutes(1)));
        }
        reserve(userId, session.getId());
        final Long newAssistantId;
        try {
            newAssistantId = tx.execute(status -> {
                LocalDateTime now = LocalDateTime.now();
                int rows = messageMapper.update(null, Wrappers.<Entities.AiMessage>lambdaUpdate()
                        .eq(Entities.AiMessage::getId, target.getId())
                        .in(Entities.AiMessage::getStatus, List.of("COMPLETED", "STOPPED", "FAILED"))
                        .set(Entities.AiMessage::getStatus, "SUPERSEDED")
                        .set(Entities.AiMessage::getUpdatedAt, now));
                if (rows == 0) throw BizException.conflict("AI_MESSAGE_NOT_LATEST", "该回答状态已变化，无法重新生成");
                Entities.AiMessage fresh = new Entities.AiMessage();
                fresh.setSessionId(session.getId());
                fresh.setUserId(userId);
                fresh.setRole("ASSISTANT");
                fresh.setContent("");
                fresh.setStatus("STREAMING");
                fresh.setCreatedAt(now);
                fresh.setUpdatedAt(now);
                messageMapper.insert(fresh);
                sessionMapper.update(null, Wrappers.<Entities.AiSession>lambdaUpdate().eq(Entities.AiSession::getId, session.getId())
                        .set(Entities.AiSession::getLastMessageAt, now).set(Entities.AiSession::getUpdatedAt, now));
                return fresh.getId();
            });
        } catch (RuntimeException e) {
            release(userId, session.getId());
            throw e;
        }
        return buildSse(userId, session.getId(), preceding.getId(), newAssistantId, preceding.getContent(), true);
    }

    private ResponseEntity<StreamingResponseBody> buildSse(Long userId, Long sessionId, Long userMessageId, Long assistantId,
                                                           String rawContent, boolean regenerate) {
        String traceId = MDC.get("traceId");
        StreamingResponseBody body = out -> runStream(out, traceId, userId, sessionId, userMessageId, assistantId, rawContent, regenerate);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/event-stream;charset=UTF-8"))
                .cacheControl(CacheControl.noCache())
                .header("Cache-Control", "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .body(body);
    }

    private String autoTitle(String content) {
        String t = content.replaceAll("\\s+", " ").trim();
        if (t.isEmpty()) return "新对话";
        int cp = t.codePointCount(0, t.length());
        return cp <= 30 ? t : t.substring(0, t.offsetByCodePoints(0, 30));
    }

    private void runStream(OutputStream out, String traceId, Long userId, Long sessionId, Long currentUserMessageId,
                           Long assistantId, String userRaw, boolean regenerate) {
        if (traceId != null) MDC.put("traceId", traceId);
        SseWriter writer = new SseWriter(out);
        ScheduledFuture<?> heartbeat = heartbeatScheduler.scheduleAtFixedRate(() -> {
            if (!writer.isClosed()) writer.comment("ping");
        }, 15, 15, TimeUnit.SECONDS);
        long startNanos = System.nanoTime();
        StringBuilder answer = new StringBuilder();
        // 明确转人工/投诉的轮次先缓冲回答，待生成结束后清除“已记录/已受理”等未经确认的表述再统一下发
        boolean bufferDeltas = handoffIntent(userRaw);
        List<Map<String, Object>> toolTraces = new ArrayList<>();
        List<Map<String, Object>> products = null;
        Map<String, Object> ticketDraft = null;
        List<RagService.RagSnippet> snippets = List.of();
        int[] tokens = new int[2];
        Integer[] firstToken = new Integer[1];
        String[] finishReason = new String[1];
        boolean toolSuccess = false;
        try {
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("sessionId", sessionId);
            meta.put("userMessageId", currentUserMessageId);
            meta.put("assistantMessageId", assistantId);
            meta.put("regenerate", regenerate);
            writer.send("meta", meta);

            Entities.AiSession session = sessionMapper.selectById(sessionId);
            Entities.AiMessage prevUser = messageMapper.selectOne(Wrappers.<Entities.AiMessage>lambdaQuery()
                    .eq(Entities.AiMessage::getSessionId, sessionId).eq(Entities.AiMessage::getRole, "USER")
                    .lt(Entities.AiMessage::getId, currentUserMessageId).ne(Entities.AiMessage::getStatus, "SUPERSEDED")
                    .orderByDesc(Entities.AiMessage::getId).last("LIMIT 1"));
            RagService.RagResult rag = ragService.retrieve(userRaw, prevUser == null ? null : prevUser.getContent());
            snippets = rag.snippets();
            LocalDateTime now = LocalDateTime.now();
            List<Map<String, Object>> messages = new ArrayList<>();
            messages.add(msg("system", AiPrompts.buildSystemPrompt(rag.contextText(), now)));
            if (session != null && session.getContextSummary() != null && !session.getContextSummary().isBlank()) {
                String summary = session.getContextSummary().trim();
                if (summary.length() > 800) summary = summary.substring(0, 800);
                messages.add(msg("system", "以下是较早对话的摘要（仅作背景）：" + summary));
            }
            var histQw = Wrappers.<Entities.AiMessage>lambdaQuery()
                    .eq(Entities.AiMessage::getSessionId, sessionId)
                    .in(Entities.AiMessage::getRole, List.of("USER", "ASSISTANT"))
                    .in(Entities.AiMessage::getStatus, List.of("COMPLETED", "STOPPED"))
                    .lt(Entities.AiMessage::getId, currentUserMessageId)
                    .orderByDesc(Entities.AiMessage::getId).last("LIMIT 12");
            if (session != null && session.getSummaryUntilMessageId() != null) {
                histQw.gt(Entities.AiMessage::getId, session.getSummaryUntilMessageId());
            }
            List<Entities.AiMessage> history = new ArrayList<>(messageMapper.selectList(histQw));
            Collections.reverse(history);
            for (Entities.AiMessage h : history) {
                String text = PiiMasker.mask(h.getContent() == null ? "" : h.getContent());
                if (text.length() > 1500) text = text.substring(0, 1500) + "（历史消息已截断）";
                messages.add(msg("USER".equals(h.getRole()) ? "user" : "assistant", text));
            }
            messages.add(msg("user", PiiMasker.mask(userRaw)));

            long[] lastFlush = {System.currentTimeMillis()};
            int[] lastLen = {0};
            int toolRounds = 0;
            int totalCalls = 0;
            List<Map<String, Object>> tools = AiToolService.toolDefinitions();
            boolean limitHit = false;
            while (true) {
                long callStart = System.nanoTime();
                // 明确意图首轮强制调用对应工具：转人工/投诉→prepareTicketDraft；价格/库存/现货等商品实时问题→searchProducts
                String forcedTool = null;
                if (toolRounds == 0) {
                    if (handoffIntent(userRaw)) forcedTool = "prepareTicketDraft";
                    else if (productRealtimeIntent(userRaw) && !orderIntent(userRaw)) forcedTool = "searchProducts";
                }
                AiClient.StreamResult res = aiClient.streamChat(messages, tools, null, text -> {
                    if (firstToken[0] == null) firstToken[0] = (int) ((System.nanoTime() - callStart) / 1_000_000);
                    answer.append(text);
                    if (!bufferDeltas) {
                        writer.send("delta", Map.of("text", text));
                        long nowMs = System.currentTimeMillis();
                        if (nowMs - lastFlush[0] >= 500 || answer.length() - lastLen[0] >= 200) {
                            try {
                                messageMapper.update(null, Wrappers.<Entities.AiMessage>lambdaUpdate()
                                        .eq(Entities.AiMessage::getId, assistantId).set(Entities.AiMessage::getContent, answer.toString()));
                            } catch (Exception e) {
                                throw new PersistException();
                            }
                            lastFlush[0] = nowMs;
                            lastLen[0] = answer.length();
                        }
                    }
                }, writer::isClosed, forcedTool);
                tokens[0] += res.promptTokens();
                tokens[1] += res.completionTokens();
                if (res.finishReason() != null) finishReason[0] = res.finishReason();
                List<AiClient.ToolCall> calls = res.toolCalls() == null ? List.of() : res.toolCalls();
                if (calls.isEmpty()) break;
                if (toolRounds >= 3 || totalCalls + calls.size() > 5) {
                    limitHit = true;
                    break;
                }
                toolRounds++;
                List<Map<String, Object>> tcArray = new ArrayList<>();
                for (AiClient.ToolCall call : calls) {
                    Map<String, Object> fn = new LinkedHashMap<>();
                    fn.put("name", call.name());
                    fn.put("arguments", call.arguments());
                    Map<String, Object> tc = new LinkedHashMap<>();
                    tc.put("id", call.id());
                    tc.put("type", "function");
                    tc.put("function", fn);
                    tcArray.add(tc);
                }
                Map<String, Object> assistantToolMsg = new LinkedHashMap<>();
                assistantToolMsg.put("role", "assistant");
                assistantToolMsg.put("content", res.content() == null || res.content().isEmpty() ? "" : res.content());
                assistantToolMsg.put("tool_calls", tcArray);
                messages.add(assistantToolMsg);
                for (AiClient.ToolCall call : calls) {
                    totalCalls++;
                    String name = call.name();
                    Map<String, Object> running = new LinkedHashMap<>();
                    running.put("name", name);
                    running.put("label", AiToolService.runningLabel(name));
                    running.put("status", "RUNNING");
                    running.put("round", toolRounds);
                    writer.send("tool_status", running);
                    long toolStart = System.currentTimeMillis();
                    AiToolService.ToolExecution exec;
                    try {
                        Future<AiToolService.ToolExecution> future = toolExecutor.submit(() -> toolService.execute(userId, name, call.arguments()));
                        exec = future.get(3, TimeUnit.SECONDS);
                    } catch (TimeoutException te) {
                        exec = toolFailure("TOOL_FAILED", "工具执行超时");
                    } catch (Exception ex) {
                        exec = toolFailure("TOOL_FAILED", "工具暂不可用");
                    }
                    int elapsed = (int) (System.currentTimeMillis() - toolStart);
                    boolean ok = exec.success();
                    if (ok) toolSuccess = true;
                    Map<String, Object> done = new LinkedHashMap<>();
                    done.put("name", name);
                    done.put("label", ok ? AiToolService.doneLabel(name) : "工具执行未完成");
                    done.put("status", ok ? "DONE" : "FAILED");
                    done.put("round", toolRounds);
                    writer.send("tool_status", done);
                    if (ok && exec.productEvent() != null && !exec.productEvent().isEmpty() && products == null) {
                        products = exec.productEvent();
                        writer.send("products", Map.of("items", products));
                    }
                    if (exec.ticketDraft() != null) {
                        ticketDraft = new LinkedHashMap<>(exec.ticketDraft());
                        ticketDraft.put("sessionId", sessionId);
                        writer.send("ticket_draft", ticketDraft);
                    }
                    Map<String, Object> trace = new LinkedHashMap<>();
                    trace.put("round", toolRounds);
                    trace.put("name", name);
                    trace.put("argsSummary", PiiMasker.truncate(PiiMasker.mask(call.arguments() == null ? "{}" : call.arguments()), 300));
                    trace.put("status", ok ? "SUCCESS" : "FAILED");
                    trace.put("elapsedMs", elapsed);
                    trace.put("resultSummary", PiiMasker.truncate(PiiMasker.mask(exec.resultJson() == null ? "" : exec.resultJson()), 300));
                    toolTraces.add(trace);
                    Map<String, Object> toolMsg = new LinkedHashMap<>();
                    toolMsg.put("role", "tool");
                    toolMsg.put("tool_call_id", call.id());
                    toolMsg.put("name", name);
                    toolMsg.put("content", exec.resultJson());
                    messages.add(toolMsg);
                }
            }

            List<String> warnings = new ArrayList<>();
            boolean limitReached = false;
            if (limitHit) {
                limitReached = true;
                String fb = answer.length() == 0 ? "抱歉，我暂时无法完成查询。已为你整理问题，可点击转人工留言。" : "\n\n已为你整理问题，可点击转人工留言。";
                answer.append(fb);
                if (!bufferDeltas) writer.send("delta", Map.of("text", fb));
            }
            boolean emptyFallback = false;
            if (answer.length() == 0) {
                emptyFallback = true;
                String fb = ticketDraft != null
                        ? "已为您整理工单草稿（见上方卡片），工单尚未创建，请核对信息后点击“确认提交”。"
                        : "抱歉，我暂时没有找到合适的信息，请换个说法或点击转人工留言。";
                answer.append(fb);
                if (!bufferDeltas) writer.send("delta", Map.of("text", fb));
            }
            if (bufferDeltas) {
                String safe = finalizeTicketAnswer(answer.toString(), ticketDraft != null);
                answer.setLength(0);
                answer.append(safe);
                if (!safe.isEmpty()) writer.send("delta", Map.of("text", safe));
            } else if (TICKET_CLAIM.matcher(answer.toString()).find()) {
                // 非首轮强制路径下，若模型仍自行声称已记录/已受理，追加更正说明（保持前端已见文本与落库内容一致）
                String note = ticketDraft != null
                        ? "\n\n（说明：以上“已记录/已提交”等表述不准确，当前仅生成了工单草稿，尚未提交，请在上方卡片确认后才会正式创建工单。）"
                        : "\n\n（说明：当前未创建工单，如需人工协助请点击“转人工”生成工单草稿并确认提交。）";
                answer.append(note);
                writer.send("delta", Map.of("text", note));
            }
            String answerMode;
            if (limitReached || emptyFallback) answerMode = "FALLBACK";
            else if (toolSuccess && !snippets.isEmpty()) answerMode = "RAG_TOOL";
            else if (toolSuccess) answerMode = "TOOL";
            else if (!snippets.isEmpty()) answerMode = "RAG";
            else answerMode = "DIRECT";
            if (limitReached) warnings.add("TOOL_LIMIT_REACHED");
            if (!toolSuccess && needsRealtime(userRaw)) warnings.add(0, "NO_REALTIME_TOOL");
            List<Map<String, Object>> citations = RagService.parseCitations(answer.toString(), snippets);
            if (!citations.isEmpty()) writer.send("citations", Map.of("items", citations));
            int latency = (int) ((System.nanoTime() - startNanos) / 1_000_000);
            String finish = finishReason[0] != null ? finishReason[0] : "stop";
            finalizeAssistant(assistantId, answer.toString(), "COMPLETED", answerMode, citations, products, toolTraces,
                    tokens[0], tokens[1], firstToken[0], latency, finish, null);
            updateSession(sessionId);
            Map<String, Object> done = new LinkedHashMap<>();
            done.put("messageId", assistantId);
            done.put("finishReason", finish);
            done.put("answerMode", answerMode);
            done.put("promptTokens", tokens[0]);
            done.put("completionTokens", tokens[1]);
            done.put("firstTokenMs", firstToken[0]);
            done.put("latencyMs", latency);
            done.put("warnings", warnings);
            writer.send("done", done);
            try { summaryService.maybeSummarize(sessionId); } catch (Exception e) { log.warn("触发摘要失败: {}", e.getMessage()); }
        } catch (AiClient.AiStreamCancelledException stop) {
            try {
                int latency = (int) ((System.nanoTime() - startNanos) / 1_000_000);
                finalizeAssistant(assistantId, answer.toString(), "STOPPED", null, List.of(), products, toolTraces,
                        tokens[0], tokens[1], firstToken[0], latency, "client_stop", null);
                updateSession(sessionId);
            } catch (Exception ex) {
                log.error("保存已停止回答失败 assistantId={}", assistantId, ex);
            }
        } catch (PersistException pe) {
            failStream(writer, assistantId, sessionId, answer, toolTraces, products, tokens, firstToken, startNanos,
                    "AI_PERSIST_ERROR", "回答保存失败，请稍后重试", false);
        } catch (AiClient.AiUpstreamException ue) {
            boolean retryable = !"AI_UPSTREAM_AUTH".equals(ue.getCode());
            String message = switch (ue.getCode()) {
                case "AI_UPSTREAM_AUTH" -> "AI 服务认证失败，请联系管理员检查配置";
                case "AI_UPSTREAM_RATE_LIMIT" -> "AI 服务当前繁忙，请稍后重试或提交人工工单";
                case "AI_UPSTREAM_TIMEOUT" -> "AI 服务响应超时，请稍后重试或提交人工工单";
                default -> "AI 服务暂时不可用，请稍后重试或提交人工工单";
            };
            log.warn("AI 流失败 assistantId={} code={} msg={}", assistantId, ue.getCode(), ue.getMessage());
            failStream(writer, assistantId, sessionId, answer, toolTraces, products, tokens, firstToken, startNanos,
                    ue.getCode(), message, retryable);
        } catch (Exception e) {
            log.error("AI 流处理异常 assistantId={}", assistantId, e);
            failStream(writer, assistantId, sessionId, answer, toolTraces, products, tokens, firstToken, startNanos,
                    "AI_UPSTREAM_ERROR", "AI 客服暂时不可用，请稍后重试或提交人工工单", true);
        } finally {
            heartbeat.cancel(true);
            writer.markClosed();
            release(userId, sessionId);
            if (traceId != null) MDC.remove("traceId");
        }
    }

    private void failStream(SseWriter writer, Long assistantId, Long sessionId, StringBuilder answer, List<Map<String, Object>> traces,
                            List<Map<String, Object>> products, int[] tokens, Integer[] firstToken, long startNanos,
                            String code, String message, boolean retryable) {
        try {
            int latency = (int) ((System.nanoTime() - startNanos) / 1_000_000);
            finalizeAssistant(assistantId, answer.toString(), "FAILED", null, List.of(), products, traces,
                    tokens[0], tokens[1], firstToken[0], latency, "error", code);
            updateSession(sessionId);
        } catch (Exception ex) {
            log.error("保存失败回答异常 assistantId={}", assistantId, ex);
        }
        if (!writer.isClosed()) {
            try {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("code", code);
                err.put("message", message);
                err.put("retryable", retryable);
                writer.send("error", err);
            } catch (Exception ignored) {
                writer.markClosed();
            }
        }
    }

    private AiToolService.ToolExecution toolFailure(String code, String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("error", code);
        m.put("message", message);
        return new AiToolService.ToolExecution(false, JsonUtils.toJson(m), m, null, null, code);
    }

    private Map<String, Object> msg(String role, String content) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    static boolean needsRealtime(String question) {
        return question != null && REALTIME.matcher(question).find();
    }

    static boolean handoffIntent(String question) {
        return question != null && HANDOFF_INTENT.matcher(question).find();
    }

    static boolean productRealtimeIntent(String question) {
        return question != null && PRODUCT_REALTIME.matcher(question).find();
    }

    static boolean orderIntent(String question) {
        return question != null && ORDER_INTENT.matcher(question).find();
    }

    static String finalizeTicketAnswer(String raw, boolean hasDraft) {
        String original = raw == null ? "" : raw;
        boolean stripped = TICKET_CLAIM.matcher(original).find();
        String s = original.trim();
        if (stripped) {
            String[] parts = original.split("(?<=[。！!？?\\n])");
            StringBuilder sb = new StringBuilder();
            for (String p : parts) {
                if (!TICKET_CLAIM.matcher(p).find()) sb.append(p);
            }
            s = sb.toString().trim();
        }
        if (hasDraft) {
            if (stripped || !s.contains("确认")) {
                String reminder = "已根据您的描述整理工单草稿（见上方卡片），工单尚未创建。请核对信息后点击“确认提交”，提交后可在“我的工单”中查看处理进度。";
                s = s.isBlank() ? reminder : s + "\n\n" + reminder;
            }
        } else if (stripped) {
            String reminder = "当前未创建工单，如需人工协助请点击“转人工”生成工单草稿并确认提交。";
            s = s.isBlank() ? reminder : s + "\n\n" + reminder;
        }
        return s;
    }

    private void finalizeAssistant(Long assistantId, String content, String status, String answerMode,
                                   List<Map<String, Object>> citations, List<Map<String, Object>> products,
                                   List<Map<String, Object>> traces, int promptTokens, int completionTokens,
                                   Integer firstTokenMs, int latencyMs, String finishReason, String errorCode) {
        LocalDateTime now = LocalDateTime.now();
        messageMapper.update(null, Wrappers.<Entities.AiMessage>lambdaUpdate()
                .eq(Entities.AiMessage::getId, assistantId)
                .set(Entities.AiMessage::getContent, content == null ? "" : content)
                .set(Entities.AiMessage::getStatus, status)
                .set(Entities.AiMessage::getAnswerMode, answerMode)
                .set(Entities.AiMessage::getCitations, citations == null || citations.isEmpty() ? null : JsonUtils.toJson(citations))
                .set(Entities.AiMessage::getProducts, products == null || products.isEmpty() ? null : JsonUtils.toJson(products))
                .set(Entities.AiMessage::getToolTraces, traces == null || traces.isEmpty() ? null : JsonUtils.toJson(traces))
                .set(Entities.AiMessage::getModel, props.getChatModel())
                .set(Entities.AiMessage::getPromptTokens, promptTokens)
                .set(Entities.AiMessage::getCompletionTokens, completionTokens)
                .set(Entities.AiMessage::getFirstTokenMs, firstTokenMs)
                .set(Entities.AiMessage::getLatencyMs, latencyMs)
                .set(Entities.AiMessage::getFinishReason, finishReason)
                .set(Entities.AiMessage::getErrorCode, errorCode)
                .set(Entities.AiMessage::getUpdatedAt, now));
    }

    private void updateSession(Long sessionId) {
        LocalDateTime now = LocalDateTime.now();
        sessionMapper.update(null, Wrappers.<Entities.AiSession>lambdaUpdate()
                .eq(Entities.AiSession::getId, sessionId)
                .set(Entities.AiSession::getLastMessageAt, now)
                .set(Entities.AiSession::getUpdatedAt, now));
    }
}
