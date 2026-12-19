package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.ai.AiClient;
import com.shiguang.mall.ai.AiPrompts;
import com.shiguang.mall.ai.PiiMasker;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.AiMessageMapper;
import com.shiguang.mall.mapper.AiSessionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 长会话异步摘要：未摘要的已完成/已停止消息超过 16 条时，压缩最早 8 条（完整 USER+ASSISTANT 轮次）。
 */
@Service
public class AiSummaryService {
    private static final Logger log = LoggerFactory.getLogger(AiSummaryService.class);

    private final AiSessionMapper sessionMapper;
    private final AiMessageMapper messageMapper;
    private final AiClient aiClient;

    public AiSummaryService(AiSessionMapper sessionMapper, AiMessageMapper messageMapper, AiClient aiClient) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.aiClient = aiClient;
    }

    @Async("aiSummaryExecutor")
    public void maybeSummarize(Long sessionId) {
        try {
            if (!aiClient.isConfigured()) return;
            Entities.AiSession session = sessionMapper.selectById(sessionId);
            if (session == null || session.getDeletedAt() != null) return;
            Long cursor = session.getSummaryUntilMessageId();
            var base = Wrappers.<Entities.AiMessage>lambdaQuery()
                    .eq(Entities.AiMessage::getSessionId, sessionId)
                    .in(Entities.AiMessage::getRole, List.of("USER", "ASSISTANT"))
                    .in(Entities.AiMessage::getStatus, List.of("COMPLETED", "STOPPED"))
                    .gt(cursor != null, Entities.AiMessage::getId, cursor)
                    .orderByAsc(Entities.AiMessage::getId);
            Long count = messageMapper.selectCount(base);
            if (count == null || count <= 16) return;
            List<Entities.AiMessage> candidates = messageMapper.selectList(Wrappers.<Entities.AiMessage>lambdaQuery()
                    .eq(Entities.AiMessage::getSessionId, sessionId)
                    .in(Entities.AiMessage::getRole, List.of("USER", "ASSISTANT"))
                    .in(Entities.AiMessage::getStatus, List.of("COMPLETED", "STOPPED"))
                    .gt(cursor != null, Entities.AiMessage::getId, cursor)
                    .orderByAsc(Entities.AiMessage::getId).last("LIMIT 20"));
            List<Entities.AiMessage> selected = new ArrayList<>();
            for (int i = 0; i + 1 < candidates.size() && selected.size() < 8; ) {
                Entities.AiMessage a = candidates.get(i), b = candidates.get(i + 1);
                if ("USER".equals(a.getRole()) && "ASSISTANT".equals(b.getRole())) {
                    selected.add(a);
                    selected.add(b);
                    i += 2;
                } else {
                    i++;
                }
            }
            if (selected.size() < 2) return;
            long untilId = selected.get(selected.size() - 1).getId();
            StringBuilder dialogue = new StringBuilder();
            if (session.getContextSummary() != null && !session.getContextSummary().isBlank()) {
                dialogue.append("已有摘要（请合并更新）：").append(session.getContextSummary().trim()).append("\n\n");
            }
            dialogue.append("新增对话：\n");
            for (Entities.AiMessage m : selected) {
                String who = "USER".equals(m.getRole()) ? "用户" : "客服";
                String content = PiiMasker.mask(m.getContent() == null ? "" : m.getContent());
                if (content.length() > 800) content = content.substring(0, 800) + "…";
                dialogue.append(who).append("：").append(content).append('\n');
            }
            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> sys = new LinkedHashMap<>();
            sys.put("role", "system");
            sys.put("content", AiPrompts.SUMMARY_PROMPT.trim());
            messages.add(sys);
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("role", "user");
            user.put("content", dialogue.toString());
            messages.add(user);
            String summary = aiClient.chatOnce(messages, 400);
            if (summary == null || summary.isBlank()) return;
            summary = summary.trim();
            if (summary.length() > 600) summary = summary.substring(0, 600);
            if (summary.length() > 800) summary = summary.substring(0, 800);
            sessionMapper.update(null, Wrappers.<Entities.AiSession>lambdaUpdate()
                    .eq(Entities.AiSession::getId, sessionId)
                    .set(Entities.AiSession::getContextSummary, summary)
                    .set(Entities.AiSession::getSummaryUntilMessageId, untilId)
                    .set(Entities.AiSession::getUpdatedAt, LocalDateTime.now()));
        } catch (Exception e) {
            log.warn("会话摘要生成失败 sessionId={}: {}", sessionId, e.getMessage());
        }
    }
}
