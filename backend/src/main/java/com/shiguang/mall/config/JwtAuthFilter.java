package com.shiguang.mall.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.AuthUser;
import com.shiguang.mall.common.Ids;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private static final Pattern PRODUCT_DETAIL = Pattern.compile("^/api/v1/products/\\d+$");
    private static final Pattern PRODUCT_REVIEWS = Pattern.compile("^/api/v1/products/\\d+/reviews$");

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(JwtUtil jwtUtil, UserMapper userMapper, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean publicPath = isPublic(path, request.getMethod());
        boolean requireLogin = path.equals("/api/v1/files/images");

        AuthUser principal = null;
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7).trim();
            try {
                Claims claims = jwtUtil.parse(token);
                Long userId = Long.valueOf(claims.getSubject());
                String role = claims.get("role", String.class);
                Integer ver = claims.get("ver", Integer.class);
                Entities.User user = userMapper.selectById(userId);
                if (user != null && "ENABLED".equals(user.getStatus()) && role != null && role.equals(user.getRole())
                        && ver != null && ver.equals(user.getTokenVersion())) {
                    principal = new AuthUser(user.getId(), user.getRole(), user.getUsername(), user.getTokenVersion());
                }
            } catch (Exception ignored) {
                // 无效令牌按未登录处理
            }
        }

        if (principal != null) {
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + principal.role())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        if (publicPath && !requireLogin) {
            chain.doFilter(request, response);
            return;
        }

        if (principal == null) {
            writeError(response, 401, "AUTH_UNAUTHORIZED", "登录状态无效或已过期，请重新登录");
            return;
        }

        if (path.startsWith("/api/v1/admin/")) {
            if (!principal.isAdmin()) {
                writeError(response, 403, "ROLE_NOT_ALLOWED", "当前账号无权访问管理端接口");
                return;
            }
        } else if (requireLogin) {
            // 上传接口允许任意已登录角色进入，由业务层按 scene 校验
        } else if (!principal.isUser()) {
            writeError(response, 403, "ROLE_NOT_ALLOWED", "管理员账号不能访问用户端接口");
            return;
        }

        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private boolean isPublic(String path, String method) {
        if ("GET".equalsIgnoreCase(method)) {
            if (path.equals("/api/v1/categories/tree") || path.equals("/api/v1/products")
                    || PRODUCT_DETAIL.matcher(path).matches() || PRODUCT_REVIEWS.matcher(path).matches()) {
                return true;
            }
        }
        if (path.startsWith("/api/v1/auth/")) return true;
        if (path.startsWith("/uploads/") || path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")
                || path.equals("/error") || path.equals("/favicon.ico")) {
            return true;
        }
        return false;
    }

    private void writeError(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String traceId = org.slf4j.MDC.get("traceId");
        if (traceId == null || traceId.isBlank()) traceId = Ids.uuid32().substring(0, 12);
        objectMapper.writeValue(response.getWriter(), new ApiResponse<>(code, message, null, traceId));
    }
}
