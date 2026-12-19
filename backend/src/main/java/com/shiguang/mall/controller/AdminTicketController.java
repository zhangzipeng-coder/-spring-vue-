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
@RequestMapping("/api/v1/admin/tickets")
public class AdminTicketController {
    private final TicketService ticketService;

    public AdminTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(@RequestParam(required = false) String status,
                                                             @RequestParam(required = false) String category,
                                                             @RequestParam(required = false) String source,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer page,
                                                             @RequestParam(required = false) Integer size) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(ticketService.listAdmin(status, category, source, keyword, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        return ApiResponse.ok(ticketService.detailAdmin(id));
    }

    @PostMapping("/{id}/messages")
    public ApiResponse<Map<String, Object>> message(@PathVariable Long id, @Valid @RequestBody Dtos.TicketMessageReq req) {
        return ApiResponse.ok(ticketService.addAdminMessage(SecurityUtils.requireAdmin().id(), id, req.content()));
    }

    @PostMapping("/{id}/close")
    public ApiResponse<Map<String, Object>> close(@PathVariable Long id) {
        return ApiResponse.ok(ticketService.closeAdmin(SecurityUtils.requireAdmin().id(), id));
    }
}
