package com.wzut.iiot.vo;

import java.util.List;
import lombok.Data;

/** 当前用户的角色与权限列表（实时联查数据库） */
@Data
public class MeVO {
    private Long userId;
    private String username;
    private List<String> roles;
    private List<String> permissions;
}
