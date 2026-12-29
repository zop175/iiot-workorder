package com.wzut.iiot.dto;

import java.util.List;
import lombok.Data;

/** 分配角色（全量覆盖） */
@Data
public class AssignRoleDTO {
    private List<Long> roleIds;
}
