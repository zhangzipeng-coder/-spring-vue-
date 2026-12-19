package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.ProductCategoryMapper;
import com.shiguang.mall.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CategoryService {
    private final ProductCategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    public CategoryService(ProductCategoryMapper categoryMapper, ProductMapper productMapper) {
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
    }

    public List<Map<String, Object>> publicTree() {
        List<Entities.ProductCategory> all = categoryMapper.selectList(Wrappers.<Entities.ProductCategory>lambdaQuery()
                .isNull(Entities.ProductCategory::getDeletedAt)
                .eq(Entities.ProductCategory::getStatus, "ENABLED")
                .orderByAsc(Entities.ProductCategory::getSortNo)
                .orderByAsc(Entities.ProductCategory::getId));
        Map<Long, List<Entities.ProductCategory>> byParent = new HashMap<>();
        for (Entities.ProductCategory c : all) {
            if (Objects.equals(c.getLevel(), 2)) {
                byParent.computeIfAbsent(c.getParentId(), k -> new ArrayList<>()).add(c);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Entities.ProductCategory c : all) {
            if (Objects.equals(c.getLevel(), 1)) {
                Map<String, Object> node = new LinkedHashMap<>();
                node.put("id", c.getId());
                node.put("name", c.getName());
                node.put("iconUrl", c.getIconUrl());
                node.put("sortNo", c.getSortNo());
                List<Map<String, Object>> children = new ArrayList<>();
                for (Entities.ProductCategory child : byParent.getOrDefault(c.getId(), List.of())) {
                    Map<String, Object> ch = new LinkedHashMap<>();
                    ch.put("id", child.getId());
                    ch.put("name", child.getName());
                    ch.put("iconUrl", child.getIconUrl());
                    ch.put("sortNo", child.getSortNo());
                    children.add(ch);
                }
                node.put("children", children);
                result.add(node);
            }
        }
        return result;
    }

    public List<Map<String, Object>> adminTree() {
        List<Entities.ProductCategory> all = categoryMapper.selectList(Wrappers.<Entities.ProductCategory>lambdaQuery()
                .isNull(Entities.ProductCategory::getDeletedAt)
                .orderByAsc(Entities.ProductCategory::getSortNo)
                .orderByAsc(Entities.ProductCategory::getId));
        Map<Long, List<Entities.ProductCategory>> byParent = new HashMap<>();
        for (Entities.ProductCategory c : all) {
            if (Objects.equals(c.getLevel(), 2)) {
                byParent.computeIfAbsent(c.getParentId(), k -> new ArrayList<>()).add(c);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Entities.ProductCategory c : all) {
            if (Objects.equals(c.getLevel(), 1)) result.add(adminNode(c, byParent.getOrDefault(c.getId(), List.of())));
        }
        return result;
    }

    private Map<String, Object> adminNode(Entities.ProductCategory c, List<Entities.ProductCategory> children) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("id", c.getId());
        node.put("parentId", c.getParentId());
        node.put("level", c.getLevel());
        node.put("name", c.getName());
        node.put("iconUrl", c.getIconUrl());
        node.put("sortNo", c.getSortNo());
        node.put("status", c.getStatus());
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.ProductCategory child : children) list.add(adminNode(child, List.of()));
        node.put("children", list);
        return node;
    }

    @Transactional
    public Map<String, Object> create(Dtos.CategoryReq req) {
        Long parentId = req.parentId();
        int level;
        if (parentId == 0) {
            level = 1;
        } else {
            Entities.ProductCategory parent = categoryMapper.selectById(parentId);
            if (parent == null || parent.getDeletedAt() != null || !Objects.equals(parent.getLevel(), 1)) {
                throw BizException.validation("父分类不存在或不是一级分类");
            }
            if (!"ENABLED".equals(parent.getStatus())) throw BizException.validation("父分类已禁用，不能新增二级分类");
            level = 2;
        }
        String name = req.name().trim();
        if (name.isEmpty() || name.length() > 20) throw BizException.validation("分类名称长度需为 1-20 字");
        Long dup = categoryMapper.selectCount(Wrappers.<Entities.ProductCategory>lambdaQuery()
                .eq(Entities.ProductCategory::getParentId, parentId)
                .eq(Entities.ProductCategory::getName, name)
                .isNull(Entities.ProductCategory::getDeletedAt));
        if (dup != null && dup > 0) throw BizException.badRequest("同级分类名称已存在");
        LocalDateTime now = LocalDateTime.now();
        Entities.ProductCategory c = new Entities.ProductCategory();
        c.setParentId(parentId);
        c.setLevel(level);
        c.setName(name);
        c.setIconUrl(req.iconUrl() == null || req.iconUrl().isBlank() ? null : req.iconUrl().trim());
        c.setSortNo(req.sortNo() == null ? 0 : req.sortNo());
        c.setStatus("ENABLED");
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        categoryMapper.insert(c);
        return adminNode(c, List.of());
    }

    @Transactional
    public Map<String, Object> update(Long id, Dtos.CategoryUpdateReq req) {
        Entities.ProductCategory c = require(id);
        if (req.name() != null) {
            String name = req.name().trim();
            if (name.isEmpty() || name.length() > 20) throw BizException.validation("分类名称长度需为 1-20 字");
            Long dup = categoryMapper.selectCount(Wrappers.<Entities.ProductCategory>lambdaQuery()
                    .eq(Entities.ProductCategory::getParentId, c.getParentId())
                    .eq(Entities.ProductCategory::getName, name)
                    .ne(Entities.ProductCategory::getId, id)
                    .isNull(Entities.ProductCategory::getDeletedAt));
            if (dup != null && dup > 0) throw BizException.badRequest("同级分类名称已存在");
            c.setName(name);
        }
        if (req.iconUrl() != null) c.setIconUrl(req.iconUrl().isBlank() ? null : req.iconUrl().trim());
        if (req.sortNo() != null) c.setSortNo(req.sortNo());
        c.setUpdatedAt(LocalDateTime.now());
        categoryMapper.updateById(c);
        if (Objects.equals(c.getLevel(), 2)) refreshSearchTextByCategory(id);
        return adminNode(c, List.of());
    }

    private void refreshSearchTextByCategory(Long categoryId) {
        List<Entities.Product> products = productMapper.selectList(Wrappers.<Entities.Product>lambdaQuery()
                .eq(Entities.Product::getCategoryId, categoryId).isNull(Entities.Product::getDeletedAt));
        if (products.isEmpty()) return;
        Entities.ProductCategory cat = categoryMapper.selectById(categoryId);
        for (Entities.Product p : products) {
            StringBuilder sb = new StringBuilder();
            sb.append(p.getName() == null ? "" : p.getName()).append(' ');
            if (p.getSubtitle() != null) sb.append(p.getSubtitle()).append(' ');
            if (p.getBrand() != null) sb.append(p.getBrand()).append(' ');
            List<String> tags = com.shiguang.mall.common.JsonUtils.parseList(p.getTags(), String.class);
            for (String t : tags) sb.append(t).append(' ');
            if (cat != null) sb.append(cat.getName());
            String text = sb.toString().trim();
            if (text.length() > 1000) text = text.substring(0, 1000);
            Entities.Product upd = new Entities.Product();
            upd.setId(p.getId());
            upd.setSearchText(text);
            productMapper.updateById(upd);
        }
    }

    @Transactional
    public Map<String, Object> updateStatus(Long id, String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) throw BizException.validation("分类状态不合法");
        Entities.ProductCategory c = require(id);
        if ("DISABLED".equals(status)) {
            List<Long> categoryIds = new ArrayList<>();
            categoryIds.add(id);
            if (Objects.equals(c.getLevel(), 1)) {
                List<Entities.ProductCategory> children = categoryMapper.selectList(Wrappers.<Entities.ProductCategory>lambdaQuery()
                        .eq(Entities.ProductCategory::getParentId, id).isNull(Entities.ProductCategory::getDeletedAt));
                children.forEach(ch -> categoryIds.add(ch.getId()));
            }
            Long onSale = productMapper.selectCount(Wrappers.<Entities.Product>lambdaQuery()
                    .in(Entities.Product::getCategoryId, categoryIds)
                    .eq(Entities.Product::getStatus, "ON_SALE")
                    .isNull(Entities.Product::getDeletedAt));
            if (onSale != null && onSale > 0) throw BizException.conflict("CATEGORY_HAS_ON_SALE_PRODUCTS", "该分类下仍有在售商品，无法禁用");
        }
        c.setStatus(status);
        c.setUpdatedAt(LocalDateTime.now());
        categoryMapper.updateById(c);
        return adminNode(c, List.of());
    }

    @Transactional
    public void delete(Long id) {
        Entities.ProductCategory c = require(id);
        Long children = categoryMapper.selectCount(Wrappers.<Entities.ProductCategory>lambdaQuery()
                .eq(Entities.ProductCategory::getParentId, id).isNull(Entities.ProductCategory::getDeletedAt));
        if (children != null && children > 0) throw BizException.conflict("CATEGORY_NOT_EMPTY", "该分类下仍有子分类，无法删除");
        Long products = productMapper.selectCount(Wrappers.<Entities.Product>lambdaQuery()
                .eq(Entities.Product::getCategoryId, id).isNull(Entities.Product::getDeletedAt));
        if (products != null && products > 0) throw BizException.conflict("CATEGORY_NOT_EMPTY", "该分类下仍有商品，无法删除");
        c.setDeletedAt(LocalDateTime.now());
        c.setUpdatedAt(LocalDateTime.now());
        categoryMapper.updateById(c);
    }

    private Entities.ProductCategory require(Long id) {
        Entities.ProductCategory c = categoryMapper.selectById(id);
        if (c == null || c.getDeletedAt() != null) throw BizException.notFound("分类不存在");
        return c;
    }

    public List<Long> resolveCategoryIds(Long categoryId) {
        if (categoryId == null) return null;
        Entities.ProductCategory c = categoryMapper.selectById(categoryId);
        if (c == null || c.getDeletedAt() != null) return List.of(-1L);
        if (Objects.equals(c.getLevel(), 1)) {
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            List<Entities.ProductCategory> children = categoryMapper.selectList(Wrappers.<Entities.ProductCategory>lambdaQuery()
                    .eq(Entities.ProductCategory::getParentId, c.getId()).isNull(Entities.ProductCategory::getDeletedAt));
            children.forEach(ch -> ids.add(ch.getId()));
            return ids;
        }
        return List.of(c.getId());
    }
}
