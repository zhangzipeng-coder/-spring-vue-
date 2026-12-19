package com.shiguang.mall.config;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.BizException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.validation.BindException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Object>> handleBiz(BizException e) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(e.getStatus());
        e.getHeaders().forEach(builder::header);
        return builder.body(ApiResponse.error(e.getCode(), e.getMessage(), e.getData()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidation(MethodArgumentNotValidException e) {
        List<Map<String, String>> errors = new ArrayList<>();
        e.getBindingResult().getFieldErrors().forEach(fe -> {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("field", fe.getField());
            item.put("message", fe.getDefaultMessage() == null ? "参数不合法" : fe.getDefaultMessage());
            errors.add(item);
        });
        e.getBindingResult().getGlobalErrors().forEach(ge -> {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("field", ge.getObjectName());
            item.put("message", ge.getDefaultMessage() == null ? "参数不合法" : ge.getDefaultMessage());
            errors.add(item);
        });
        String message = errors.isEmpty() ? "参数校验失败" : errors.get(0).get("message");
        return ResponseEntity.badRequest().body(ApiResponse.error("VALIDATION_ERROR", message, Map.of("fieldErrors", errors)));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Object>> handleBind(BindException e) {
        List<Map<String, String>> errors = new ArrayList<>();
        e.getFieldErrors().forEach(fe -> {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("field", fe.getField());
            item.put("message", fe.getDefaultMessage() == null ? "参数不合法" : fe.getDefaultMessage());
            errors.add(item);
        });
        return ResponseEntity.badRequest().body(ApiResponse.error("VALIDATION_ERROR", "参数校验失败", Map.of("fieldErrors", errors)));
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class,
            MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class, MissingRequestHeaderException.class,
            MissingServletRequestPartException.class, IllegalArgumentException.class})
    public ResponseEntity<ApiResponse<Object>> handleBadRequest(Exception e) {
        String message = "请求参数不合法";
        if (e instanceof MissingServletRequestParameterException ex) message = "缺少参数：" + ex.getParameterName();
        else if (e instanceof MethodArgumentTypeMismatchException ex) message = "参数类型错误：" + ex.getName();
        else if (e instanceof MissingRequestHeaderException ex) message = "缺少请求头：" + ex.getHeaderName();
        else if (e instanceof HttpMessageNotReadableException) message = "请求体格式不正确";
        return ResponseEntity.badRequest().body(ApiResponse.error("VALIDATION_ERROR", message, null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleUploadSize(MaxUploadSizeExceededException e) {
        return ResponseEntity.badRequest().body(ApiResponse.error("FILE_TOO_LARGE", "图片大小不能超过 5MB", null));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNotFound(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("NOT_FOUND", "资源不存在", null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethod(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(ApiResponse.error("VALIDATION_ERROR", "请求方法不支持", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleOther(Exception e) {
        log.error("未预期异常 traceId={}", org.slf4j.MDC.get("traceId"), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("INTERNAL_ERROR", "服务器开小差了，请稍后重试", null));
    }
}
