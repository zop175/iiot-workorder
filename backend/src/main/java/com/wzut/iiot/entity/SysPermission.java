package com.wzut.iiot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

/** 实体：sys_permission 表。仅用于数据层，绝不直接返回前端 */
@Data
@TableName("sys_permission")
public class SysPermission {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String permCode;
    private String permName;
    private String module;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
