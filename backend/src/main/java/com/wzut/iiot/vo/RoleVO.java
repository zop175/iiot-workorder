package com.wzut.iiot.vo;

import java.util.List;
import lombok.Data;

/** 角色出参（含已分配的权限） */
@Data
public class RoleVO {
    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    private List<Long> permIds;
    private List<String> permCodes;
}
