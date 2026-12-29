package com.wzut.iiot.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.util.List;

/** 登录主体，保存在 SecurityContext；权限编码来自数据库实时联查 */
@Data
@AllArgsConstructor
public class LoginUser {
    private Long userId;
    private String username;
    private List<String> roles;
    private List<String> permissions;
}
