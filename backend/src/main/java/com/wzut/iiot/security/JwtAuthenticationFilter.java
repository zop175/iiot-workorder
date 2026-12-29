package com.wzut.iiot.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wzut.iiot.common.R;
import com.wzut.iiot.entity.SysUser;
import com.wzut.iiot.entity.TokenBlacklist;
import com.wzut.iiot.mapper.TokenBlacklistMapper;
import com.wzut.iiot.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 每次请求：验签 → 查 token_blacklist（退出后旧 Token 401）→ 实时联查 5 张 RBAC 表得角色与权限 → 写 SecurityContext。
 * 权限不缓存，故管理员改权限后即时生效。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwt;
    private final UserMapper userMapper;
    private final TokenBlacklistMapper blacklistMapper;
    private final ObjectMapper mapper;

    public JwtAuthenticationFilter(JwtTokenProvider jwt, UserMapper userMapper,
                                   TokenBlacklistMapper blacklistMapper, ObjectMapper mapper) {
        this.jwt = jwt; this.userMapper = userMapper; this.blacklistMapper = blacklistMapper; this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) { chain.doFilter(req, resp); return; }

        String token = header.substring(7);
        try {
            Claims claims = jwt.parse(token);
            String jti = claims.getId();
            Long count = blacklistMapper.selectCount(
                    new LambdaQueryWrapper<TokenBlacklist>().eq(TokenBlacklist::getJti, jti));
            if (count != null && count > 0) { unauthorized(resp); return; }

            Object uidClaim = claims.get("uid");
            if (!(uidClaim instanceof Number)) { unauthorized(resp); return; }
            long uid = ((Number) uidClaim).longValue();

            SysUser user = userMapper.selectById(uid);
            if (user == null || !Integer.valueOf(1).equals(user.getEnabled())) { unauthorized(resp); return; }

            List<String> perms = userMapper.selectPermCodesByUserId(uid);
            List<String> roles = userMapper.selectRoleCodesByUserId(uid);
            LoginUser loginUser = new LoginUser(uid, user.getUsername(), roles, perms);

            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    loginUser, null, perms.stream().map(SimpleGrantedAuthority::new).toList());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (JwtException | IllegalArgumentException e) {
            unauthorized(resp);
            return;
        }
        chain.doFilter(req, resp);
    }

    private void unauthorized(HttpServletResponse resp) throws IOException {
        SecurityContextHolder.clearContext();
        resp.setStatus(401);
        resp.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(resp.getWriter(), R.fail(401, "凭证无效或已失效，请重新登录"));
    }
}
