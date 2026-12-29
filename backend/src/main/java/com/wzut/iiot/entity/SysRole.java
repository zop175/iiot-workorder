package com.wzut.iiot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

/** 实体：sys_role 表。仅用于数据层，绝不直接返回前端 */
@Data
@TableName("sys_role")
public class SysRole {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
