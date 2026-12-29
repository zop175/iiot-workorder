package com.wzut.iiot.controller;

import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.R;
import com.wzut.iiot.dto.LoginDTO;
import com.wzut.iiot.dto.RegisterDTO;
import com.wzut.iiot.service.AuthService;
import com.wzut.iiot.vo.LoginVO;
import com.wzut.iiot.vo.MeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 认证接口（4 个）：注册 / 登录 / 退出 / 当前用户权限 */
@Tag(name = "认证 /auth")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @Operation(summary = "注册（新用户默认 OPERATOR 最低权限角色）")
    @PostMapping("/register")
    public R<Long> register(@Valid @RequestBody RegisterDTO dto) { return R.ok(authService.register(dto)); }

    @Operation(summary = "登录，返回 JWT（2h 过期）")
    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody LoginDTO dto) { return R.ok(authService.login(dto)); }

    @Operation(summary = "退出登录（服务端把 jti 写入黑名单，旧 Token 之后返回 401）")
    @PostMapping("/logout")
    public R<Void> logout(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw BusinessException.unauthorized("凭证无效或已失效，请重新登录");
        }
        authService.logout(auth.substring(7));
        return R.ok();
    }

    @Operation(summary = "查询当前用户的角色和权限列表（实时联查数据库）")
    @GetMapping("/me")
    public R<MeVO> me() { return R.ok(authService.me()); }
}
