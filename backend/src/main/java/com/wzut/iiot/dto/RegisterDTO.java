package com.wzut.iiot.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/** 注册入参：用户名/邮箱唯一性、密码规则均由后端校验 */
@Data
public class RegisterDTO {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 64, message = "用户名长度需为 3-64 位")
    private String username;
    @NotBlank(message = "密码不能为空")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9]).{6,}$", message = "密码长度至少 6 位，且必须同时包含字母和数字")
    private String password;
    private String realName;
    @Email(message = "邮箱格式不正确")
    private String email;
}
