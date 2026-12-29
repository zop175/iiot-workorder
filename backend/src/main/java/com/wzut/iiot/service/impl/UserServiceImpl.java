package com.wzut.iiot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.UserCreateDTO;
import com.wzut.iiot.dto.UserUpdateDTO;
import com.wzut.iiot.entity.*;
import com.wzut.iiot.mapper.*;
import com.wzut.iiot.service.UserService;
import com.wzut.iiot.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** 用户管理业务层：CRUD、禁用/启用、分配角色 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final WorkOrderMapper workOrderMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageVO<UserVO> page(long pageNum, long pageSize, String keyword, Integer enabled) {
        LambdaQueryWrapper<SysUser> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        if (enabled != null) w.eq(SysUser::getEnabled, enabled);
        w.orderByAsc(SysUser::getId);
        Page<SysUser> p = userMapper.selectPage(new Page<>(pageNum, pageSize), w);
        return PageVO.of(p, this::toVO);
    }

    @Override
    public UserVO get(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) throw BusinessException.notFound("用户不存在");
        return toVO(u);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(UserCreateDTO dto) {
        Long c = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername()));
        if (c != null && c > 0) throw BusinessException.conflict("用户名已存在");
        SysUser u = new SysUser();
        u.setUsername(dto.getUsername());
        u.setPassword(passwordEncoder.encode(dto.getPassword()));
        u.setRealName(dto.getRealName()); u.setEmail(dto.getEmail()); u.setEnabled(1);
        userMapper.insert(u);
        SysRole op = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, "OPERATOR"));
        if (op != null) {
            SysUserRole ur = new SysUserRole(); ur.setUserId(u.getId()); ur.setRoleId(op.getId());
            userRoleMapper.insert(ur);
        }
        return u.getId();
    }

    @Override
    public void update(Long id, UserUpdateDTO dto) {
        SysUser u = userMapper.selectById(id);
        if (u == null) throw BusinessException.notFound("用户不存在");
        if (dto.getRealName() != null) u.setRealName(dto.getRealName());
        if (dto.getEmail() != null) u.setEmail(dto.getEmail());
        if (dto.getEnabled() != null) u.setEnabled(dto.getEnabled());   // 禁用/启用
        userMapper.updateById(u);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (userMapper.selectById(id) == null) throw BusinessException.notFound("用户不存在");
        Long n = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getReporterId, id).or().eq(WorkOrder::getAssigneeId, id));
        if (n != null && n > 0) throw BusinessException.conflict("该用户有关联工单，不能删除");
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        userMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long id, List<Long> roleIds) {
        if (userMapper.selectById(id) == null) throw BusinessException.notFound("用户不存在");
        List<Long> ids = roleIds == null ? new ArrayList<>() : roleIds;
        for (Long rid : ids) {
            if (roleMapper.selectById(rid) == null) throw BusinessException.badRequest("角色不存在: " + rid);
        }
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        for (Long rid : ids) {
            SysUserRole ur = new SysUserRole(); ur.setUserId(id); ur.setRoleId(rid);
            userRoleMapper.insert(ur);   // 全量覆盖，支持一个用户多个角色
        }
    }

    private UserVO toVO(SysUser u) {
        UserVO v = new UserVO();
        v.setId(u.getId()); v.setUsername(u.getUsername()); v.setRealName(u.getRealName());
        v.setEmail(u.getEmail()); v.setEnabled(u.getEnabled()); v.setCreatedAt(u.getCreatedAt());
        v.setRoles(userMapper.selectRoleCodesByUserId(u.getId()));
        return v;   // 刻意不含 password
    }
}
