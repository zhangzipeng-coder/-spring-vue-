package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminBasicController {
    private final AdminUserService adminUserService;
    private final CategoryService categoryService;
    private final ProductService productService;
    private final OrderService orderService;
    private final ReviewService reviewService;

    public AdminBasicController(AdminUserService adminUserService, CategoryService categoryService, ProductService productService,
                                OrderService orderService, ReviewService reviewService) {
        this.adminUserService = adminUserService;
        this.categoryService = categoryService;
        this.productService = productService;
        this.orderService = orderService;
        this.reviewService = reviewService;
    }

    @GetMapping("/users")
    public ApiResponse<PageResult<Map<String, Object>>> users(@RequestParam(required = false) String keyword,
                                                              @RequestParam(required = false) String status,
                                                              @RequestParam(required = false) String role,
                                                              @RequestParam(required = false) Integer page,
                                                              @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(adminUserService.list(keyword, status, role, page, size));
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<Map<String, Object>> userStatus(@PathVariable Long id, @Valid @RequestBody Dtos.StatusReq req) {
        return ApiResponse.ok(adminUserService.updateStatus(SecurityUtils.requireAdmin().id(), id, req.status()));
    }

    @GetMapping("/categories/tree")
    public ApiResponse<List<Map<String, Object>>> categoryTree() {
        return ApiResponse.ok(categoryService.adminTree());
    }

    @PostMapping("/categories")
    public ApiResponse<Map<String, Object>> createCategory(@Valid @RequestBody Dtos.CategoryReq req) {
        return ApiResponse.ok(categoryService.create(req));
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<Map<String, Object>> updateCategory(@PathVariable Long id, @Valid @RequestBody Dtos.CategoryUpdateReq req) {
        return ApiResponse.ok(categoryService.update(id, req));
    }

    @PutMapping("/categories/{id}/status")
    public ApiResponse<Map<String, Object>> categoryStatus(@PathVariable Long id, @Valid @RequestBody Dtos.StatusReq req) {
        return ApiResponse.ok(categoryService.updateStatus(id, req.status()));
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
        return ApiResponse.ok();
    }

    @GetMapping("/products")
    public ApiResponse<PageResult<Map<String, Object>>> products(@RequestParam(required = false) String keyword,
                                                                 @RequestParam(required = false) Long categoryId,
                                                                 @RequestParam(required = false) String status,
                                                                 @RequestParam(required = false) Integer page,
                                                                 @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(productService.adminList(keyword, categoryId, status, page, size));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<Map<String, Object>> productDetail(@PathVariable Long id) {
        return ApiResponse.ok(productService.adminDetail(id));
    }

    @PostMapping("/products")
    public ApiResponse<Map<String, Object>> createProduct(@Valid @RequestBody Dtos.ProductSaveReq req) {
        return ApiResponse.ok(productService.create(req));
    }

    @PutMapping("/products/{id}")
    public ApiResponse<Map<String, Object>> updateProduct(@PathVariable Long id, @Valid @RequestBody Dtos.ProductSaveReq req) {
        return ApiResponse.ok(productService.update(id, req));
    }

    @PutMapping("/products/{id}/on-sale")
    public ApiResponse<Map<String, Object>> onSale(@PathVariable Long id, @RequestBody(required = false) Dtos.ProductVersionReq req) {
        return ApiResponse.ok(productService.onSale(id, req));
    }

    @PutMapping("/products/{id}/off-shelf")
    public ApiResponse<Map<String, Object>> offShelf(@PathVariable Long id) {
        return ApiResponse.ok(productService.offShelf(id));
    }

    @DeleteMapping("/products/{id}")
    public ApiResponse<Void> deleteProduct(@PathVariable Long id) {
        productService.delete(id);
        return ApiResponse.ok();
    }

    @GetMapping("/orders")
    public ApiResponse<PageResult<Map<String, Object>>> orders(@RequestParam(required = false) String orderNo,
                                                               @RequestParam(required = false) String username,
                                                               @RequestParam(required = false) String status,
                                                               @RequestParam(required = false) String createdFrom,
                                                               @RequestParam(required = false) String createdTo,
                                                               @RequestParam(required = false) Integer page,
                                                               @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(orderService.adminList(orderNo, username, status, createdFrom, createdTo, page, size));
    }

    @GetMapping("/orders/{id}")
    public ApiResponse<Map<String, Object>> orderDetail(@PathVariable Long id) {
        return ApiResponse.ok(orderService.adminDetail(id));
    }

    @PutMapping("/orders/{id}/ship")
    public ApiResponse<Map<String, Object>> ship(@PathVariable Long id, @Valid @RequestBody Dtos.ShipReq req) {
        return ApiResponse.ok(orderService.ship(SecurityUtils.requireAdmin().id(), id, req));
    }

    @PutMapping("/orders/{id}/cancel")
    public ApiResponse<Map<String, Object>> cancel(@PathVariable Long id, @Valid @RequestBody Dtos.CancelReq req) {
        if (req.reason() == null || req.reason().isBlank()) throw com.shiguang.mall.common.BizException.validation("取消原因长度需为 1-200 字");
        return ApiResponse.ok(orderService.cancelByAdmin(SecurityUtils.requireAdmin().id(), id, req.reason()));
    }

    @GetMapping("/reviews")
    public ApiResponse<PageResult<Map<String, Object>>> reviews(@RequestParam(required = false) String productKeyword,
                                                                @RequestParam(required = false) Integer rating,
                                                                @RequestParam(required = false) String status,
                                                                @RequestParam(required = false) Integer page,
                                                                @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(reviewService.adminList(productKeyword, rating, status, page, size));
    }

    @PutMapping("/reviews/{id}/status")
    public ApiResponse<Map<String, Object>> reviewStatus(@PathVariable Long id, @Valid @RequestBody Dtos.StatusReq req) {
        return ApiResponse.ok(reviewService.adminUpdateStatus(id, req.status()));
    }
}
