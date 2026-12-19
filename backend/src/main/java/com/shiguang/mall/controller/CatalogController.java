package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.service.CategoryService;
import com.shiguang.mall.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CategoryService categoryService;
    private final ProductService productService;

    public CatalogController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @GetMapping("/categories/tree")
    public ApiResponse<List<Map<String, Object>>> tree() {
        return ApiResponse.ok(categoryService.publicTree());
    }

    @GetMapping("/products")
    public ApiResponse<PageResult<Map<String, Object>>> products(@RequestParam(required = false) String q,
                                                                 @RequestParam(required = false) Long categoryId,
                                                                 @RequestParam(required = false) BigDecimal minPrice,
                                                                 @RequestParam(required = false) BigDecimal maxPrice,
                                                                 @RequestParam(required = false) String sort,
                                                                 @RequestParam(required = false) Integer page,
                                                                 @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(productService.publicSearch(q, categoryId, minPrice, maxPrice, sort, page, size));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        var current = SecurityUtils.current();
        Long uid = current != null && current.isUser() ? current.id() : null;
        return ApiResponse.ok(productService.publicDetail(id, uid));
    }

    @GetMapping("/products/{id}/reviews")
    public ApiResponse<PageResult<Map<String, Object>>> reviews(@PathVariable Long id,
                                                                @RequestParam(required = false) Integer page,
                                                                @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(productService.publicReviews(id, page, size));
    }
}
