package com.wzut.iiot.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wzut.iiot.common.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** 401 统一 JSON 响应 */
@Component
public class RestAuthEntryPoint implements AuthenticationEntryPoint {
    private final ObjectMapper mapper;
    public RestAuthEntryPoint(ObjectMapper mapper) { this.mapper = mapper; }

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse resp, AuthenticationException e) throws IOException {
        resp.setStatus(401);
        resp.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(resp.getWriter(), R.fail(401, "凭证无效或已失效，请重新登录"));
    }
}
