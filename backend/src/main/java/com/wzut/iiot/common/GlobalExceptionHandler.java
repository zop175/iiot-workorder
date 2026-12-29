package com.wzut.iiot.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/** 全局异常处理：HTTP 状态码与业务 code 一致，响应体始终为 R，不返回 Java 堆栈 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<R<Void>> handleBusiness(BusinessException e) {
        return ResponseEntity.status(e.getCode()).body(R.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<R<Void>> handleValid(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(this::format).collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(R.fail(400, "参数校验失败 -> " + detail));
    }

    private String format(FieldError f) { return f.getField() + ": " + f.getDefaultMessage(); }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<R<Void>> handleConstraint(ConstraintViolationException e) {
        return ResponseEntity.badRequest().body(R.fail(400, "参数校验失败 -> " + e.getMessage()));
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<R<Void>> handleMedia(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(R.fail(400, "请求体格式错误，请使用 application/json"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Void>> handleOther(Exception e) {
        log.error("服务器内部错误", e);   // 仅服务端记日志
        return ResponseEntity.status(500).body(R.fail(500, "服务器内部错误，请稍后重试"));
    }
}
