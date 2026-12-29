package com.wzut.iiot.util;

import com.wzut.iiot.security.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;

/** 当前登录用户与权限工具 */
public final class SecurityUtils {
    private SecurityUtils() {}

    public static LoginUser current() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof LoginUser u) return u;
        return null;
    }
    public static Long userId() { LoginUser u = current(); return u == null ? null : u.getUserId(); }
    public static String username() { LoginUser u = current(); return u == null ? null : u.getUsername(); }
    public static List<String> permissions() {
        LoginUser u = current();
        return u == null || u.getPermissions() == null ? Collections.emptyList() : u.getPermissions();
    }
    public static boolean hasPermission(String code) { return permissions().contains(code); }
}
