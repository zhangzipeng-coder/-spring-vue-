package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.RateLimiterService;
import com.shiguang.mall.config.JwtUtil;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.UserMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class AuthService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RateLimiterService rateLimiterService;
    private final Cache<String, LoginFail> loginFails = Caffeine.newBuilder().maximumSize(10_000).expireAfterWrite(30, TimeUnit.MINUTES).build();

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil, RateLimiterService rateLimiterService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.rateLimiterService = rateLimiterService;
    }

    public Map<String, Object> register(Dtos.RegisterReq req, String ip) {
        String username = req.username().trim();
        Long count = userMapper.selectCount(Wrappers.<Entities.User>lambdaQuery().eq(Entities.User::getUsername, username));
        if (count != null && count > 0) {
            throw BizException.badRequest("AUTH_USERNAME_EXISTS", "用户名已存在");
        }
        String nickname = req.nickname() == null || req.nickname().isBlank() ? username : req.nickname().trim();
        if (nickname.length() < 2 || nickname.length() > 20) throw BizException.validation("昵称长度需为 2-20 个字符");
        LocalDateTime now = LocalDateTime.now();
        Entities.User user = new Entities.User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setNickname(nickname);
        user.setRole("USER");
        user.setStatus("ENABLED");
        user.setTokenVersion(0);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        try {
            userMapper.insert(user);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw BizException.badRequest("AUTH_USERNAME_EXISTS", "用户名已存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtUtil.issue(user.getId(), user.getRole(), user.getTokenVersion()));
        result.put("expiresIn", jwtUtil.getExpireSeconds());
        result.put("user", summary(user));
        return result;
    }

    public Map<String, Object> login(Dtos.LoginReq req, String ip) {
        String username = req.username().trim();
        String key = username.toLowerCase() + "|" + ip;
        String ipKey = "login:ip:" + ip;
        if (!rateLimiterService.tryAcquire(ipKey, 30, Duration.ofMinutes(1))) {
            throw BizException.tooMany("RATE_LIMITED", "登录尝试过于频繁，请稍后再试", rateLimiterService.retryAfterSeconds(ipKey, Duration.ofMinutes(1)));
        }
        long nowMs = System.currentTimeMillis();
        LoginFail fail = loginFails.getIfPresent(key);
        if (fail != null && fail.lockUntil > nowMs) {
            long retry = Math.max(1, (fail.lockUntil - nowMs + 999) / 1000);
            throw BizException.tooMany("AUTH_LOGIN_LOCKED", "连续登录失败次数过多，请 10 分钟后再试", retry);
        }
        Entities.User user = userMapper.selectOne(Wrappers.<Entities.User>lambdaQuery().eq(Entities.User::getUsername, username).last("LIMIT 1"));
        boolean matched = user != null && passwordEncoder.matches(req.password(), user.getPasswordHash());
        if (!matched) {
            LoginFail f = fail == null || fail.lockUntil != 0 && fail.lockUntil <= nowMs ? new LoginFail() : fail;
            f.count++;
            if (f.count >= 5) {
                f.lockUntil = nowMs + 10 * 60 * 1000L;
                loginFails.put(key, f);
                throw BizException.tooMany("AUTH_LOGIN_LOCKED", "连续登录失败 5 次，账号已锁定 10 分钟", 600);
            }
            loginFails.put(key, f);
            throw new BizException(HttpStatus.UNAUTHORIZED, "AUTH_BAD_CREDENTIALS", "用户名或密码错误");
        }
        if ("DISABLED".equals(user.getStatus())) {
            throw BizException.forbidden("AUTH_ACCOUNT_DISABLED", "账号已被禁用，请联系管理员");
        }
        loginFails.invalidate(key);
        LocalDateTime now = LocalDateTime.now();
        Entities.User update = new Entities.User();
        update.setId(user.getId());
        update.setLastLoginAt(now);
        userMapper.updateById(update);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtUtil.issue(user.getId(), user.getRole(), user.getTokenVersion()));
        result.put("expiresIn", jwtUtil.getExpireSeconds());
        Map<String, Object> u = summary(user);
        u.put("status", user.getStatus());
        result.put("user", u);
        return result;
    }

    private Map<String, Object> summary(Entities.User user) {
        Map<String, Object> u = new LinkedHashMap<>();
        u.put("id", user.getId());
        u.put("username", user.getUsername());
        u.put("nickname", user.getNickname());
        u.put("avatarUrl", user.getAvatarUrl());
        u.put("role", user.getRole());
        return u;
    }

    private static final class LoginFail {
        int count;
        long lockUntil;
    }
}
