package com.wzut.iiot.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wzut.iiot.common.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** 403 统一 JSON 响应（主要 403 由 PermissionAspect → 全局异常处理产生） */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {
    private final ObjectMapper mapper;
    public RestAccessDeniedHandler(ObjectMapper mapper) { this.mapper = mapper; }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse resp, AccessDeniedException e) throws IOException {
        resp.setStatus(403);
        resp.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(resp.getWriter(), R.fail(403, "无权限执行该操作"));
    }
}
