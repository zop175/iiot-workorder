package com.wzut.iiot.vo;

import lombok.Data;

/** 登录出参：只返回 token 与基本信息，不返回密码 */
@Data
public class LoginVO {
    private String token;
    private String tokenType;
    private Long expiresIn;
    private Long userId;
    private String username;
}
