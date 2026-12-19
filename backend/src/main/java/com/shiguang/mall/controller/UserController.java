package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> me() {
        return ApiResponse.ok(userService.me(SecurityUtils.requireUserId()));
    }

    @PutMapping
    public ApiResponse<Map<String, Object>> update(@Valid @RequestBody Dtos.UpdateProfileReq req) {
        return ApiResponse.ok(userService.updateMe(SecurityUtils.requireUserId(), req));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody Dtos.ChangePasswordReq req) {
        userService.changePassword(SecurityUtils.requireUserId(), req);
        return ApiResponse.ok();
    }

    @GetMapping("/preferences")
    public ApiResponse<Map<String, Object>> getPreferences() {
        return ApiResponse.ok(userService.getPreferences(SecurityUtils.requireUserId()));
    }

    @PutMapping("/preferences")
    public ApiResponse<Map<String, Object>> savePreferences(@Valid @RequestBody Dtos.PreferenceReq req) {
        return ApiResponse.ok(userService.savePreferences(SecurityUtils.requireUserId(), req));
    }

    @GetMapping("/addresses")
    public ApiResponse<List<Map<String, Object>>> addresses() {
        return ApiResponse.ok(userService.listAddresses(SecurityUtils.requireUserId()));
    }

    @PostMapping("/addresses")
    public ApiResponse<Map<String, Object>> addAddress(@Valid @RequestBody Dtos.AddressReq req) {
        return ApiResponse.ok(userService.addAddress(SecurityUtils.requireUserId(), req));
    }

    @PutMapping("/addresses/{id}")
    public ApiResponse<Map<String, Object>> updateAddress(@PathVariable Long id, @Valid @RequestBody Dtos.AddressReq req) {
        return ApiResponse.ok(userService.updateAddress(SecurityUtils.requireUserId(), id, req));
    }

    @DeleteMapping("/addresses/{id}")
    public ApiResponse<Void> deleteAddress(@PathVariable Long id) {
        userService.deleteAddress(SecurityUtils.requireUserId(), id);
        return ApiResponse.ok();
    }

    @PutMapping("/addresses/{id}/default")
    public ApiResponse<Map<String, Object>> setDefault(@PathVariable Long id) {
        return ApiResponse.ok(userService.setDefaultAddress(SecurityUtils.requireUserId(), id));
    }
}
