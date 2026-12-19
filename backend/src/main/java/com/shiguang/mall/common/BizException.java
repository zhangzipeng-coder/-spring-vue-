package com.shiguang.mall.common;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class BizException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final Object data;
    private final Map<String, String> headers;

    public BizException(HttpStatus status, String code, String message) {
        this(status, code, message, null, Map.of());
    }

    public BizException(HttpStatus status, String code, String message, Object data) {
        this(status, code, message, data, Map.of());
    }

    public BizException(HttpStatus status, String code, String message, Object data, Map<String, String> headers) {
        super(message);
        this.status = status;
        this.code = code;
        this.data = data;
        this.headers = headers == null ? Map.of() : headers;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public Object getData() { return data; }
    public Map<String, String> getHeaders() { return headers; }

    public static BizException badRequest(String message) { return new BizException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message); }
    public static BizException badRequest(String code, String message) { return new BizException(HttpStatus.BAD_REQUEST, code, message); }
    public static BizException validation(String message) { return new BizException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message); }
    public static BizException unauthorized(String message) { return new BizException(HttpStatus.UNAUTHORIZED, "AUTH_UNAUTHORIZED", message); }
    public static BizException forbidden(String code, String message) { return new BizException(HttpStatus.FORBIDDEN, code, message); }
    public static BizException notFound(String message) { return new BizException(HttpStatus.NOT_FOUND, "NOT_FOUND", message); }
    public static BizException conflict(String code, String message) { return new BizException(HttpStatus.CONFLICT, code, message); }
    public static BizException tooMany(String code, String message, long retryAfterSeconds) {
        return new BizException(HttpStatus.TOO_MANY_REQUESTS, code, message, null, Map.of("Retry-After", String.valueOf(Math.max(1, retryAfterSeconds))));
    }
    public static BizException of(HttpStatus status, String code, String message) { return new BizException(status, code, message); }
}
