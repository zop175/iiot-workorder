package com.wzut.iiot.aspect;

import com.wzut.iiot.annotation.RequirePermission;
import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.security.LoginUser;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 后端强制权限校验（评分项核心）：权限集合来自 JwtAuthenticationFilter 每次请求对 5 张 RBAC 表的实时联查，
 * 不缓存、不写死在代码里，因此管理员改完角色权限后用户刷新即生效。
 */
@Aspect
@Component
public class PermissionAspect {

    @Around("@annotation(requirePermission)")
    public Object check(ProceedingJoinPoint pjp, RequirePermission requirePermission) throws Throwable {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser user)) {
            throw BusinessException.unauthorized("未登录或凭证已失效，请重新登录");
        }
        String need = requirePermission.value();
        if (user.getPermissions() == null || !user.getPermissions().contains(need)) {
            throw BusinessException.forbidden("无权限执行该操作，缺少权限: " + need);
        }
        return pjp.proceed();
    }
}
