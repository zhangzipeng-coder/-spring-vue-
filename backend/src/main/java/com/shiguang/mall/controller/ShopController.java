package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.BehaviorService;
import com.shiguang.mall.service.CartService;
import com.shiguang.mall.service.FavoriteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ShopController {
    private final CartService cartService;
    private final FavoriteService favoriteService;
    private final BehaviorService behaviorService;

    public ShopController(CartService cartService, FavoriteService favoriteService, BehaviorService behaviorService) {
        this.cartService = cartService;
        this.favoriteService = favoriteService;
        this.behaviorService = behaviorService;
    }

    @GetMapping("/cart")
    public ApiResponse<Map<String, Object>> cart() {
        return ApiResponse.ok(cartService.getCart(SecurityUtils.requireUserId()));
    }

    @PostMapping("/cart/items")
    public ApiResponse<Map<String, Object>> addCart(@Valid @RequestBody Dtos.CartAddReq req) {
        int qty = req.quantity() == null ? 1 : req.quantity();
        return ApiResponse.ok(cartService.add(SecurityUtils.requireUserId(), req.productId(), qty));
    }

    @PutMapping("/cart/items/{id}")
    public ApiResponse<Map<String, Object>> updateCart(@PathVariable Long id, @Valid @RequestBody Dtos.CartUpdateReq req) {
        return ApiResponse.ok(cartService.update(SecurityUtils.requireUserId(), id, req.quantity()));
    }

    @DeleteMapping("/cart/items/{id}")
    public ApiResponse<Void> deleteCart(@PathVariable Long id) {
        cartService.delete(SecurityUtils.requireUserId(), id);
        return ApiResponse.ok();
    }

    @GetMapping("/favorites")
    public ApiResponse<PageResult<Map<String, Object>>> favorites(@RequestParam(required = false) Integer page,
                                                                  @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(favoriteService.list(SecurityUtils.requireUserId(), page, size));
    }

    @PostMapping("/favorites/{productId}")
    public ApiResponse<Map<String, Object>> addFavorite(@PathVariable Long productId) {
        return ApiResponse.ok(favoriteService.add(SecurityUtils.requireUserId(), productId));
    }

    @DeleteMapping("/favorites/{productId}")
    public ApiResponse<Map<String, Object>> removeFavorite(@PathVariable Long productId) {
        return ApiResponse.ok(favoriteService.remove(SecurityUtils.requireUserId(), productId));
    }

    @PostMapping("/behaviors/batch")
    public ApiResponse<Map<String, Object>> batchBehaviors(@Valid @RequestBody Dtos.BehaviorBatchReq req) {
        return ApiResponse.ok(behaviorService.batch(SecurityUtils.requireUserId(), req));
    }
}
