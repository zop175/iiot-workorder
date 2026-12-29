package com.wzut.iiot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wzut.iiot.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

/** 用户数据层；两个联查用于 RBAC 权限实时生效（每次请求都查，不缓存） */
public interface UserMapper extends BaseMapper<SysUser> {

    @Select("SELECT DISTINCT p.perm_code FROM sys_permission p " +
           "JOIN sys_role_permission rp ON rp.perm_id = p.id " +
           "JOIN sys_user_role ur ON ur.role_id = rp.role_id " +
           "WHERE ur.user_id = #{userId}")
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);

    @Select("SELECT DISTINCT r.role_code FROM sys_role r " +
           "JOIN sys_user_role ur ON ur.role_id = r.id " +
           "WHERE ur.user_id = #{userId}")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);
}
