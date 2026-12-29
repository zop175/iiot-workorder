package com.wzut.iiot.vo;

import lombok.Data;

/** 权限出参 */
@Data
public class PermissionVO {
    private Long id;
    private String permCode;
    private String permName;
    private String module;
}
