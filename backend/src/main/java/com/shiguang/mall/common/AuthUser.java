package com.shiguang.mall.common;

public record AuthUser(Long id, String role, String username, Integer tokenVersion) {
    public boolean isUser() { return "USER".equals(role); }
    public boolean isAdmin() { return "ADMIN".equals(role); }
}
