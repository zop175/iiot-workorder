package com.wzut.iiot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

/** 实体：token_blacklist 表。仅用于数据层，绝不直接返回前端 */
@Data
@TableName("token_blacklist")
public class TokenBlacklist {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String jti;
    private LocalDateTime expireAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
