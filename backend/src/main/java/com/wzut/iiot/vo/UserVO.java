package com.wzut.iiot.vo;

import java.util.List;
import java.time.LocalDateTime;
import lombok.Data;

/** 用户出参：刻意不含 password 字段 */
@Data
public class UserVO {
    private Long id;
    private String username;
    private String realName;
    private String email;
    private Integer enabled;
    private List<String> roles;
    private LocalDateTime createdAt;
}
