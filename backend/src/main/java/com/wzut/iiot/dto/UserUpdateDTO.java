package com.wzut.iiot.dto;

import lombok.Data;

/** 修改用户 / 禁用启用 */
@Data
public class UserUpdateDTO {
    private String realName;
    private String email;
    private Integer enabled;
}
