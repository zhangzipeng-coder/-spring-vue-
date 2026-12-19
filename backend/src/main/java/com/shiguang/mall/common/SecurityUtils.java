package com.shiguang.mall.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static AuthUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return null;
        Object principal = authentication.getPrincipal();
        return principal instanceof AuthUser u ? u : null;
    }

    public static Long userId() {
        AuthUser u = current();
        return u == null ? null : u.id();
    }

    public static Long requireUserId() {
        AuthUser u = current();
        if (u == null) throw BizException.unauthorized("请先登录");
        if (!u.isUser()) throw BizException.forbidden("ROLE_NOT_ALLOWED", "当前账号无权访问用户端接口");
        return u.id();
    }

    public static AuthUser requireAdmin() {
        AuthUser u = current();
        if (u == null) throw BizException.unauthorized("请先登录");
        if (!u.isAdmin()) throw BizException.forbidden("ROLE_NOT_ALLOWED", "当前账号无权访问管理端接口");
        return u;
    }

    public static AuthUser requireAny() {
        AuthUser u = current();
        if (u == null) throw BizException.unauthorized("请先登录");
        return u;
    }
}
