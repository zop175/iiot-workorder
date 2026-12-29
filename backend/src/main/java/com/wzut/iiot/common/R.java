package com.wzut.iiot.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import java.io.Serializable;

/** 统一接口返回格式 {code,message,data,timestamp}，绝不返回实体或异常堆栈 */
@Data
@JsonInclude(JsonInclude.Include.ALWAYS)   // data 为 null 时也保留字段，保证格式统一
public class R<T> implements Serializable {
    private int code;
    private String message;
    private T data;
    private long timestamp;

    private R(int code, String message, T data) {
        this.code = code; this.message = message; this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    public static <T> R<T> ok(T data) { return new R<>(200, "操作成功", data); }
    public static R<Void> ok() { return new R<>(200, "操作成功", null); }
    public static <T> R<T> fail(int code, String message) { return new R<>(code, message, null); }
}
