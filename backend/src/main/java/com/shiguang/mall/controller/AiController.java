package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.AiChatService;
import com.shiguang.mall.service.AiSessionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final AiSessionService sessionService;
    private final AiChatService chatService;

    public AiController(AiSessionService sessionService, AiChatService chatService) {
        this.sessionService = sessionService;
        this.chatService = chatService;
    }

    @PostMapping("/sessions")
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody(required = false) Dtos.AiSessionReq req) {
        return ApiResponse.ok(sessionService.create(SecurityUtils.requireUserId(), req));
    }

    @GetMapping("/sessions")
    public ApiResponse<PageResult<Map<String, Object>>> sessions(@RequestParam(required = false) Integer page,
                                                                 @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(sessionService.list(SecurityUtils.requireUserId(), page, size));
    }

    @GetMapping("/sessions/{id}/messages")
    public ApiResponse<Map<String, Object>> messages(@PathVariable Long id, @RequestParam(required = false) Long beforeId,
                                                     @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(sessionService.messages(SecurityUtils.requireUserId(), id, beforeId, size));
    }

    @PatchMapping("/sessions/{id}")
    public ApiResponse<Map<String, Object>> rename(@PathVariable Long id, @Valid @RequestBody Dtos.AiSessionReq req) {
        return ApiResponse.ok(sessionService.rename(SecurityUtils.requireUserId(), id, req));
    }

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sessionService.delete(SecurityUtils.requireUserId(), id);
        return ApiResponse.ok();
    }

    @PostMapping("/sessions/{id}/messages/stream")
    public ResponseEntity<StreamingResponseBody> stream(@PathVariable Long id, @Valid @RequestBody Dtos.AiStreamReq req) {
        return chatService.streamMessage(SecurityUtils.requireUserId(), id, req);
    }

    @PostMapping("/messages/{id}/regenerate")
    public ResponseEntity<StreamingResponseBody> regenerate(@PathVariable Long id) {
        return chatService.regenerate(SecurityUtils.requireUserId(), id);
    }

    @PostMapping("/messages/{id}/feedback")
    public ApiResponse<Map<String, Object>> feedback(@PathVariable Long id, @Valid @RequestBody Dtos.AiFeedbackReq req) {
        return ApiResponse.ok(sessionService.feedback(SecurityUtils.requireUserId(), id, req));
    }
}
