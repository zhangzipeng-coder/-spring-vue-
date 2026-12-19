package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminUserService {
    private final UserMapper userMapper;

    public AdminUserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public PageResult<Map<String, Object>> list(String keyword, String status, String role, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        var qw = Wrappers.<Entities.User>lambdaQuery()
                .eq(status != null && !status.isBlank(), Entities.User::getStatus, status)
                .eq(role != null && !role.isBlank(), Entities.User::getRole, role)
                .orderByDesc(Entities.User::getCreatedAt).orderByDesc(Entities.User::getId);
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            qw.and(w -> w.like(Entities.User::getUsername, k).or().like(Entities.User::getNickname, k).or().like(Entities.User::getPhone, k));
        }
        Page<Entities.User> mp = new Page<>(p, s);
        IPage<Entities.User> result = userMapper.selectPage(mp, qw);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.User u : result.getRecords()) list.add(view(u));
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    @Transactional
    public Map<String, Object> updateStatus(Long adminId, Long targetId, String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) throw BizException.validation("用户状态不合法");
        Entities.User target = userMapper.selectById(targetId);
        if (target == null) throw BizException.notFound("用户不存在");
        if ("ADMIN".equals(target.getRole()) || targetId.equals(adminId)) {
            throw BizException.forbidden("ROLE_NOT_ALLOWED", "不能修改管理员或自己的状态");
        }
        target.setStatus(status);
        if ("DISABLED".equals(status)) target.setTokenVersion((target.getTokenVersion() == null ? 0 : target.getTokenVersion()) + 1);
        target.setUpdatedAt(java.time.LocalDateTime.now());
        userMapper.updateById(target);
        return view(target);
    }

    private Map<String, Object> view(Entities.User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("nickname", u.getNickname());
        m.put("avatarUrl", u.getAvatarUrl());
        m.put("phone", u.getPhone());
        m.put("email", u.getEmail());
        m.put("role", u.getRole());
        m.put("status", u.getStatus());
        m.put("lastLoginAt", u.getLastLoginAt());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }
}
