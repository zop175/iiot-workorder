package com.wzut.iiot.service.impl;

import com.wzut.iiot.dto.LoginDTO;
import com.wzut.iiot.dto.RegisterDTO;
import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.entity.*;
import com.wzut.iiot.mapper.*;
import com.wzut.iiot.security.JwtTokenProvider;
import com.wzut.iiot.security.LoginUser;
import com.wzut.iiot.service.AuthService;
import com.wzut.iiot.util.SecurityUtils;
import com.wzut.iiot.vo.LoginVO;
import com.wzut.iiot.vo.MeVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 认证业务层：注册 / 登录 / 退出(服务端黑名单) / 当前用户权限 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final TokenBlacklistMapper blacklistMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwt;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterDTO dto) {
        Long c = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername()));
        if (c != null && c > 0) throw BusinessException.conflict("用户名已存在");
        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            Long ec = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, dto.getEmail()));
            if (ec != null && ec > 0) throw BusinessException.conflict("邮箱已被占用");
        }
        // Service 层二次校验密码规则（@Pattern 之外再兜底，防止绕过 Controller 调用）
        String pwd = dto.getPassword();
        if (pwd == null || pwd.length() < 6 || !pwd.matches(".*[A-Za-z].*") || !pwd.matches(".*[0-9].*")) {
            throw BusinessException.badRequest("密码长度至少 6 位，且必须同时包含字母和数字");
        }
        SysUser u = new SysUser();
        u.setUsername(dto.getUsername());
        u.setPassword(passwordEncoder.encode(pwd));   // BCrypt 加盐哈希，禁止明文
        u.setRealName(dto.getRealName());
        u.setEmail(dto.getEmail());
        u.setEnabled(1);
        userMapper.insert(u);

        // 新用户默认分配最低权限角色 OPERATOR（角色存在数据库里，不写死权限）
        SysRole op = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, "OPERATOR"));
        if (op != null) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(u.getId()); ur.setRoleId(op.getId());
            userRoleMapper.insert(ur);
        }
        return u.getId();
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername()));
        // 登录失败统一提示，不泄露「用户不存在」还是「密码错误」
        if (u == null || !Integer.valueOf(1).equals(u.getEnabled())
                || !passwordEncoder.matches(dto.getPassword(), u.getPassword())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        String token = jwt.generate(u.getId(), u.getUsername());
        LoginVO vo = new LoginVO();
        vo.setToken(token); vo.setTokenType("Bearer"); vo.setExpiresIn(jwt.getExpiration() / 1000);
        vo.setUserId(u.getId()); vo.setUsername(u.getUsername());
        return vo;
    }

    @Override
    public void logout(String token) {
        Claims c;
        try { c = jwt.parse(token); }
        catch (Exception e) { throw BusinessException.unauthorized("凭证无效或已失效，请重新登录"); }
        String jti = c.getId();
        Long n = blacklistMapper.selectCount(new LambdaQueryWrapper<TokenBlacklist>().eq(TokenBlacklist::getJti, jti));
        if (n != null && n > 0) return;   // 幂等
        TokenBlacklist b = new TokenBlacklist();
        b.setJti(jti);
        b.setExpireAt(LocalDateTime.now().plusSeconds(jwt.getExpiration() / 1000));
        b.setCreatedAt(LocalDateTime.now());
        blacklistMapper.insert(b);       // 服务端使凭证失效：之后旧 Token 一律 401
    }

    @Override
    public MeVO me() {
        LoginUser lu = SecurityUtils.current();
        if (lu == null) throw BusinessException.unauthorized("未登录或凭证已失效，请重新登录");
        // 实时联查数据库，管理员改权限后刷新即可见（权限不缓存）
        List<String> roles = userMapper.selectRoleCodesByUserId(lu.getUserId());
        List<String> perms = userMapper.selectPermCodesByUserId(lu.getUserId());
        MeVO vo = new MeVO();
        vo.setUserId(lu.getUserId()); vo.setUsername(lu.getUsername());
        vo.setRoles(roles); vo.setPermissions(perms);
        return vo;
    }
}
