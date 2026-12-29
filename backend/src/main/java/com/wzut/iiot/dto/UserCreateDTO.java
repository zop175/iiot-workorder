package com.wzut.iiot.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/** 管理员新增用户 */
@Data
public class UserCreateDTO {
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9]).{6,}$", message = "密码长度至少 6 位，且必须同时包含字母和数字")
    private String password;
    private String realName;
    private String email;
}
