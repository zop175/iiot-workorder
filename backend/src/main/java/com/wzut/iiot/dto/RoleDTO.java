package com.wzut.iiot.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/** 新增/修改角色 */
@Data
public class RoleDTO {
    @NotBlank(message = "角色编码不能为空")
    private String roleCode;
    @NotBlank(message = "角色名称不能为空")
    private String roleName;
    private String description;
}
