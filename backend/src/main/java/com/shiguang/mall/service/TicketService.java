package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.Ids;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class TicketService {
    private static final Set<String> CATEGORIES = Set.of("PRODUCT", "ORDER", "ACCOUNT", "COMPLAINT", "OTHER");

    private final ServiceTicketMapper ticketMapper;
    private final ServiceTicketMessageMapper messageMapper;
    private final AiSessionMapper sessionMapper;
    private final AiMessageMapper aiMessageMapper;
    private final UserMapper userMapper;

    public TicketService(ServiceTicketMapper ticketMapper, ServiceTicketMessageMapper messageMapper, AiSessionMapper sessionMapper,
                         AiMessageMapper aiMessageMapper, UserMapper userMapper) {
        this.ticketMapper = ticketMapper;
        this.messageMapper = messageMapper;
        this.sessionMapper = sessionMapper;
        this.aiMessageMapper = aiMessageMapper;
        this.userMapper = userMapper;
    }

    @Transactional
    public Map<String, Object> create(Long userId, Dtos.TicketCreateReq req) {
        String category = req.category() == null ? "" : req.category().trim();
        if (!CATEGORIES.contains(category)) throw BizException.validation("工单类型不合法");
        String subject = req.subject().trim();
        String description = req.description().trim();
        if (subject.length() < 2 || subject.length() > 100) throw BizException.validation("主题长度需为 2-100 字");
        if (description.length() < 5 || description.length() > 2000) throw BizException.validation("描述长度需为 5-2000 字");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Long todayCount = ticketMapper.selectCount(Wrappers.<Entities.ServiceTicket>lambdaQuery()
                .eq(Entities.ServiceTicket::getUserId, userId)
                .ge(Entities.ServiceTicket::getCreatedAt, todayStart).lt(Entities.ServiceTicket::getCreatedAt, todayStart.plusDays(1)));
        if (todayCount != null && todayCount >= 10) {
            long retry = Math.max(1, Duration.between(now, todayStart.plusDays(1)).getSeconds());
            throw BizException.tooMany("TICKET_DAILY_LIMIT", "今日创建工单数量已达上限（10 个），请明天再试", retry);
        }
        String source = "MANUAL";
        String snapshot = null;
        Long aiSessionId = null;
        if (req.sessionId() != null) {
            Entities.AiSession session = sessionMapper.selectOne(Wrappers.<Entities.AiSession>lambdaQuery()
                    .eq(Entities.AiSession::getId, req.sessionId()).eq(Entities.AiSession::getUserId, userId)
                    .isNull(Entities.AiSession::getDeletedAt));
            if (session != null) {
                List<Entities.AiMessage> recent = aiMessageMapper.selectList(Wrappers.<Entities.AiMessage>lambdaQuery()
                        .eq(Entities.AiMessage::getSessionId, session.getId())
                        .in(Entities.AiMessage::getStatus, List.of("COMPLETED", "STOPPED"))
                        .orderByDesc(Entities.AiMessage::getId).last("LIMIT 6"));
                if (!recent.isEmpty()) {
                    Collections.reverse(recent);
                    StringBuilder sb = new StringBuilder();
                    for (Entities.AiMessage m : recent) {
                        String who = "USER".equals(m.getRole()) ? "用户：" : "客服：";
                        String content = m.getContent() == null ? "" : m.getContent().trim().replaceAll("\\s+", " ");
                        if (content.length() > 300) content = content.substring(0, 300) + "…";
                        if (!content.isEmpty()) {
                            if (sb.length() > 0) sb.append('\n');
                            sb.append(who).append(content);
                        }
                    }
                    if (sb.length() > 0) {
                        snapshot = sb.length() > 2000 ? sb.substring(0, 2000) : sb.toString();
                        source = "AI";
                        aiSessionId = session.getId();
                    }
                }
            }
        }
        Entities.ServiceTicket ticket = new Entities.ServiceTicket();
        ticket.setTicketNo(Ids.ticketNo());
        ticket.setUserId(userId);
        ticket.setSource(source);
        ticket.setCategory(category);
        ticket.setSubject(subject);
        ticket.setDescription(description);
        ticket.setContextSnapshot(snapshot);
        ticket.setStatus("OPEN");
        ticket.setAiSessionId(aiSessionId);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        ticketMapper.insert(ticket);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", ticket.getId());
        result.put("ticketNo", ticket.getTicketNo());
        result.put("source", ticket.getSource());
        result.put("category", ticket.getCategory());
        result.put("subject", ticket.getSubject());
        result.put("status", ticket.getStatus());
        result.put("createdAt", ticket.getCreatedAt());
        return result;
    }

    public PageResult<Map<String, Object>> listUser(Long userId, String status, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.ServiceTicket> mp = new Page<>(p, s);
        IPage<Entities.ServiceTicket> result = ticketMapper.selectPage(mp, Wrappers.<Entities.ServiceTicket>lambdaQuery()
                .eq(Entities.ServiceTicket::getUserId, userId)
                .eq(status != null && !status.isBlank(), Entities.ServiceTicket::getStatus, status)
                .orderByDesc(Entities.ServiceTicket::getUpdatedAt).orderByDesc(Entities.ServiceTicket::getId));
        Map<Long, List<Entities.ServiceTicketMessage>> adminMsgs = adminMessagesByTickets(result.getRecords().stream().map(Entities.ServiceTicket::getId).toList());
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.ServiceTicket t : result.getRecords()) {
            Map<String, Object> m = summary(t);
            int unread = 0;
            for (Entities.ServiceTicketMessage msg : adminMsgs.getOrDefault(t.getId(), List.of())) {
                if (t.getUserLastReadAt() == null || msg.getCreatedAt().isAfter(t.getUserLastReadAt())) unread++;
            }
            m.put("unreadCount", unread);
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    @Transactional
    public Map<String, Object> detailUser(Long userId, Long id) {
        Entities.ServiceTicket ticket = ownTicket(userId, id);
        updateUserRead(ticket);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticket", fullTicket(ticketMapper.selectById(id)));
        result.put("messages", messages(id));
        return result;
    }

    @Transactional
    public Map<String, Object> addUserMessage(Long userId, Long id, String content) {
        String text = content == null ? "" : content.trim();
        if (text.isEmpty() || text.length() > 2000) throw BizException.validation("留言长度需为 1-2000 字");
        Entities.ServiceTicket ticket = ownTicket(userId, id);
        if ("CLOSED".equals(ticket.getStatus())) throw BizException.conflict("TICKET_CLOSED", "工单已关闭，无法继续留言");
        LocalDateTime now = LocalDateTime.now();
        Entities.ServiceTicketMessage msg = new Entities.ServiceTicketMessage();
        msg.setTicketId(id);
        msg.setSenderType("USER");
        msg.setSenderId(userId);
        msg.setContent(text);
        msg.setCreatedAt(now);
        messageMapper.insert(msg);
        String newStatus = "WAITING_USER".equals(ticket.getStatus()) ? "PROCESSING" : ticket.getStatus();
        ticketMapper.update(null, Wrappers.<Entities.ServiceTicket>lambdaUpdate()
                .eq(Entities.ServiceTicket::getId, id).ne(Entities.ServiceTicket::getStatus, "CLOSED")
                .set(Entities.ServiceTicket::getStatus, newStatus)
                .set(Entities.ServiceTicket::getLastMessageAt, now)
                .set(Entities.ServiceTicket::getUpdatedAt, now));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", messageView(msg));
        result.put("status", newStatus);
        return result;
    }

    @Transactional
    public Map<String, Object> closeUser(Long userId, Long id) {
        Entities.ServiceTicket ticket = ownTicket(userId, id);
        if ("CLOSED".equals(ticket.getStatus())) throw BizException.conflict("TICKET_CLOSED", "工单已关闭");
        LocalDateTime now = LocalDateTime.now();
        int rows = ticketMapper.update(null, Wrappers.<Entities.ServiceTicket>lambdaUpdate()
                .eq(Entities.ServiceTicket::getId, id).ne(Entities.ServiceTicket::getStatus, "CLOSED")
                .set(Entities.ServiceTicket::getStatus, "CLOSED")
                .set(Entities.ServiceTicket::getClosedAt, now)
                .set(Entities.ServiceTicket::getUpdatedAt, now));
        if (rows == 0) throw BizException.conflict("TICKET_CLOSED", "工单已关闭");
        return summary(ticketMapper.selectById(id));
    }

    public PageResult<Map<String, Object>> listAdmin(String status, String category, String source, String keyword, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        var qw = Wrappers.<Entities.ServiceTicket>lambdaQuery()
                .eq(status != null && !status.isBlank(), Entities.ServiceTicket::getStatus, status)
                .eq(category != null && !category.isBlank(), Entities.ServiceTicket::getCategory, category)
                .eq(source != null && !source.isBlank(), Entities.ServiceTicket::getSource, source)
                .orderByDesc(Entities.ServiceTicket::getUpdatedAt).orderByDesc(Entities.ServiceTicket::getId);
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            List<Long> uids = userMapper.selectList(Wrappers.<Entities.User>lambdaQuery()
                            .like(Entities.User::getUsername, k).or().like(Entities.User::getNickname, k))
                    .stream().map(Entities.User::getId).toList();
            qw.and(w -> {
                w.like(Entities.ServiceTicket::getSubject, k).or().like(Entities.ServiceTicket::getTicketNo, k);
                if (!uids.isEmpty()) w.or().in(Entities.ServiceTicket::getUserId, uids);
            });
        }
        Page<Entities.ServiceTicket> mp = new Page<>(p, s);
        IPage<Entities.ServiceTicket> result = ticketMapper.selectPage(mp, qw);
        Map<Long, String> usernames = new HashMap<>();
        userMapper.selectList(null).forEach(u -> usernames.put(u.getId(), u.getUsername()));
        Map<Long, List<Entities.ServiceTicketMessage>> userMsgs = userMessagesByTickets(result.getRecords().stream().map(Entities.ServiceTicket::getId).toList());
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.ServiceTicket t : result.getRecords()) {
            Map<String, Object> m = summary(t);
            m.put("userId", t.getUserId());
            m.put("username", usernames.get(t.getUserId()));
            int unread = 0;
            for (Entities.ServiceTicketMessage msg : userMsgs.getOrDefault(t.getId(), List.of())) {
                if (t.getAdminLastReadAt() == null || msg.getCreatedAt().isAfter(t.getAdminLastReadAt())) unread++;
            }
            m.put("unreadCount", unread);
            list.add(m);
        }
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    @Transactional
    public Map<String, Object> detailAdmin(Long id) {
        Entities.ServiceTicket ticket = ticketMapper.selectById(id);
        if (ticket == null) throw BizException.notFound("工单不存在");
        LocalDateTime now = LocalDateTime.now();
        if (ticket.getAdminLastReadAt() == null || now.isAfter(ticket.getAdminLastReadAt())) {
            ticketMapper.update(null, Wrappers.<Entities.ServiceTicket>lambdaUpdate()
                    .eq(Entities.ServiceTicket::getId, id).set(Entities.ServiceTicket::getAdminLastReadAt, now));
        }
        Entities.User user = userMapper.selectById(ticket.getUserId());
        Map<String, Object> u = new LinkedHashMap<>();
        if (user != null) {
            u.put("id", user.getId());
            u.put("username", user.getUsername());
            u.put("nickname", user.getNickname());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticket", fullTicket(ticketMapper.selectById(id)));
        result.put("user", u);
        result.put("messages", messages(id));
        return result;
    }

    @Transactional
    public Map<String, Object> addAdminMessage(Long adminId, Long id, String content) {
        String text = content == null ? "" : content.trim();
        if (text.isEmpty() || text.length() > 2000) throw BizException.validation("回复长度需为 1-2000 字");
        Entities.ServiceTicket ticket = ticketMapper.selectById(id);
        if (ticket == null) throw BizException.notFound("工单不存在");
        if ("CLOSED".equals(ticket.getStatus())) throw BizException.conflict("TICKET_CLOSED", "工单已关闭，无法继续回复");
        LocalDateTime now = LocalDateTime.now();
        Entities.ServiceTicketMessage msg = new Entities.ServiceTicketMessage();
        msg.setTicketId(id);
        msg.setSenderType("ADMIN");
        msg.setSenderId(adminId);
        msg.setContent(text);
        msg.setCreatedAt(now);
        messageMapper.insert(msg);
        ticketMapper.update(null, Wrappers.<Entities.ServiceTicket>lambdaUpdate()
                .eq(Entities.ServiceTicket::getId, id).ne(Entities.ServiceTicket::getStatus, "CLOSED")
                .set(Entities.ServiceTicket::getStatus, "WAITING_USER")
                .set(Entities.ServiceTicket::getLastMessageAt, now)
                .set(Entities.ServiceTicket::getUpdatedAt, now));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", messageView(msg));
        result.put("status", "WAITING_USER");
        return result;
    }

    @Transactional
    public Map<String, Object> closeAdmin(Long adminId, Long id) {
        Entities.ServiceTicket ticket = ticketMapper.selectById(id);
        if (ticket == null) throw BizException.notFound("工单不存在");
        if ("CLOSED".equals(ticket.getStatus())) throw BizException.conflict("TICKET_CLOSED", "工单已关闭");
        LocalDateTime now = LocalDateTime.now();
        int rows = ticketMapper.update(null, Wrappers.<Entities.ServiceTicket>lambdaUpdate()
                .eq(Entities.ServiceTicket::getId, id).ne(Entities.ServiceTicket::getStatus, "CLOSED")
                .set(Entities.ServiceTicket::getStatus, "CLOSED")
                .set(Entities.ServiceTicket::getClosedAt, now)
                .set(Entities.ServiceTicket::getUpdatedAt, now));
        if (rows == 0) throw BizException.conflict("TICKET_CLOSED", "工单已关闭");
        return summary(ticketMapper.selectById(id));
    }

    private Entities.ServiceTicket ownTicket(Long userId, Long id) {
        Entities.ServiceTicket t = ticketMapper.selectOne(Wrappers.<Entities.ServiceTicket>lambdaQuery()
                .eq(Entities.ServiceTicket::getId, id).eq(Entities.ServiceTicket::getUserId, userId));
        if (t == null) throw BizException.notFound("工单不存在");
        return t;
    }

    private void updateUserRead(Entities.ServiceTicket ticket) {
        LocalDateTime now = LocalDateTime.now();
        if (ticket.getUserLastReadAt() == null || now.isAfter(ticket.getUserLastReadAt())) {
            ticketMapper.update(null, Wrappers.<Entities.ServiceTicket>lambdaUpdate()
                    .eq(Entities.ServiceTicket::getId, ticket.getId()).set(Entities.ServiceTicket::getUserLastReadAt, now));
        }
    }

    private Map<Long, List<Entities.ServiceTicketMessage>> adminMessagesByTickets(List<Long> ticketIds) {
        if (ticketIds == null || ticketIds.isEmpty()) return Map.of();
        List<Entities.ServiceTicketMessage> list = messageMapper.selectList(Wrappers.<Entities.ServiceTicketMessage>lambdaQuery()
                .in(Entities.ServiceTicketMessage::getTicketId, ticketIds).eq(Entities.ServiceTicketMessage::getSenderType, "ADMIN"));
        Map<Long, List<Entities.ServiceTicketMessage>> map = new HashMap<>();
        for (Entities.ServiceTicketMessage m : list) map.computeIfAbsent(m.getTicketId(), k -> new ArrayList<>()).add(m);
        return map;
    }

    private Map<Long, List<Entities.ServiceTicketMessage>> userMessagesByTickets(List<Long> ticketIds) {
        if (ticketIds == null || ticketIds.isEmpty()) return Map.of();
        List<Entities.ServiceTicketMessage> list = messageMapper.selectList(Wrappers.<Entities.ServiceTicketMessage>lambdaQuery()
                .in(Entities.ServiceTicketMessage::getTicketId, ticketIds).eq(Entities.ServiceTicketMessage::getSenderType, "USER"));
        Map<Long, List<Entities.ServiceTicketMessage>> map = new HashMap<>();
        for (Entities.ServiceTicketMessage m : list) map.computeIfAbsent(m.getTicketId(), k -> new ArrayList<>()).add(m);
        return map;
    }

    private Map<String, Object> summary(Entities.ServiceTicket t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("ticketNo", t.getTicketNo());
        m.put("source", t.getSource());
        m.put("category", t.getCategory());
        m.put("subject", t.getSubject());
        m.put("status", t.getStatus());
        m.put("lastMessageAt", t.getLastMessageAt());
        m.put("updatedAt", t.getUpdatedAt());
        return m;
    }

    private Map<String, Object> fullTicket(Entities.ServiceTicket t) {
        Map<String, Object> m = summary(t);
        m.put("userId", t.getUserId());
        m.put("description", t.getDescription());
        m.put("contextSnapshot", t.getContextSnapshot());
        m.put("aiSessionId", t.getAiSessionId());
        m.put("closedAt", t.getClosedAt());
        m.put("createdAt", t.getCreatedAt());
        m.put("userLastReadAt", t.getUserLastReadAt());
        m.put("adminLastReadAt", t.getAdminLastReadAt());
        return m;
    }

    private List<Map<String, Object>> messages(Long ticketId) {
        List<Entities.ServiceTicketMessage> list = messageMapper.selectList(Wrappers.<Entities.ServiceTicketMessage>lambdaQuery()
                .eq(Entities.ServiceTicketMessage::getTicketId, ticketId).orderByAsc(Entities.ServiceTicketMessage::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Entities.ServiceTicketMessage m : list) result.add(messageView(m));
        return result;
    }

    private Map<String, Object> messageView(Entities.ServiceTicketMessage m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("senderType", m.getSenderType());
        map.put("senderId", m.getSenderId());
        map.put("content", m.getContent());
        map.put("createdAt", m.getCreatedAt());
        return map;
    }
}
