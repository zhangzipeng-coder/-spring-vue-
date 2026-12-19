package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {
    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody Dtos.TicketCreateReq req) {
        return ApiResponse.ok(ticketService.create(SecurityUtils.requireUserId(), req));
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(@RequestParam(required = false) String status,
                                                             @RequestParam(required = false) Integer page,
                                                             @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(ticketService.listUser(SecurityUtils.requireUserId(), status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(ticketService.detailUser(SecurityUtils.requireUserId(), id));
    }

    @PostMapping("/{id}/messages")
    public ApiResponse<Map<String, Object>> message(@PathVariable Long id, @Valid @RequestBody Dtos.TicketMessageReq req) {
        return ApiResponse.ok(ticketService.addUserMessage(SecurityUtils.requireUserId(), id, req.content()));
    }

    @PostMapping("/{id}/close")
    public ApiResponse<Map<String, Object>> close(@PathVariable Long id) {
        return ApiResponse.ok(ticketService.closeUser(SecurityUtils.requireUserId(), id));
    }
}
