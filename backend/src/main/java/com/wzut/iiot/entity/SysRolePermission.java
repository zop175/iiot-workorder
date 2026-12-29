package com.wzut.iiot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 实体：sys_role_permission 表。仅用于数据层，绝不直接返回前端 */
@Data
@TableName("sys_role_permission")
public class SysRolePermission {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long roleId;
    private Long permId;
}
