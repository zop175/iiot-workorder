package com.wzut.iiot.common;

import lombok.Getter;

/** 业务异常，携带 HTTP 状态码与面向用户的提示（不携带堆栈给前端） */
@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) { super(message); this.code = code; }

    public static BusinessException badRequest(String m) { return new BusinessException(400, m); }
    public static BusinessException unauthorized(String m) { return new BusinessException(401, m); }
    public static BusinessException forbidden(String m) { return new BusinessException(403, m); }
    public static BusinessException notFound(String m) { return new BusinessException(404, m); }
    public static BusinessException conflict(String m) { return new BusinessException(409, m); }
}
