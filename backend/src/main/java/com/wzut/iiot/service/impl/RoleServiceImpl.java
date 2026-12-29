package com.wzut.iiot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.dto.RoleDTO;
import com.wzut.iiot.entity.*;
import com.wzut.iiot.mapper.*;
import com.wzut.iiot.service.RoleService;
import com.wzut.iiot.vo.RoleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** 角色管理业务层：分配权限后，用户下次请求即按新权限生效（权限来自数据库实时联查） */
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserRoleMapper userRoleMapper;

    @Override
    public List<RoleVO> list() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId))
                .stream().map(this::toVO).toList();
    }

    @Override
    public RoleVO get(Long id) {
        SysRole r = roleMapper.selectById(id);
        if (r == null) throw BusinessException.notFound("角色不存在");
        return toVO(r);
    }

    @Override
    public Long create(RoleDTO dto) {
        Long c = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, dto.getRoleCode()));
        if (c != null && c > 0) throw BusinessException.conflict("角色编码已存在");
        SysRole r = new SysRole();
        r.setRoleCode(dto.getRoleCode()); r.setRoleName(dto.getRoleName()); r.setDescription(dto.getDescription());
        roleMapper.insert(r);
        return r.getId();
    }

    @Override
    public void update(Long id, RoleDTO dto) {
        SysRole r = roleMapper.selectById(id);
        if (r == null) throw BusinessException.notFound("角色不存在");
        r.setRoleName(dto.getRoleName());
        if (dto.getDescription() != null) r.setDescription(dto.getDescription());
        roleMapper.updateById(r);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (roleMapper.selectById(id) == null) throw BusinessException.notFound("角色不存在");
        Long n = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
        if (n != null && n > 0) throw BusinessException.conflict("该角色已分配给用户，不能删除");
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
        roleMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long id, List<Long> permIds) {
        if (roleMapper.selectById(id) == null) throw BusinessException.notFound("角色不存在");
        List<Long> ids = permIds == null ? new ArrayList<>() : permIds;
        for (Long pid : ids) {
            if (permissionMapper.selectById(pid) == null) throw BusinessException.badRequest("权限不存在: " + pid);
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
        for (Long pid : ids) {
            SysRolePermission rp = new SysRolePermission(); rp.setRoleId(id); rp.setPermId(pid);
            rolePermissionMapper.insert(rp);
        }
        // 无需重启、无需重新登录：JwtAuthenticationFilter 每次请求都重新联查权限
    }

    private RoleVO toVO(SysRole r) {
        RoleVO v = new RoleVO();
        v.setId(r.getId()); v.setRoleCode(r.getRoleCode()); v.setRoleName(r.getRoleName()); v.setDescription(r.getDescription());
        List<SysRolePermission> links = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, r.getId()));
        List<Long> ids = links.stream().map(SysRolePermission::getPermId).toList();
        v.setPermIds(ids);
        List<String> codes = ids.isEmpty() ? new ArrayList<>() : permissionMapper.selectBatchIds(ids)
                .stream().map(SysPermission::getPermCode).collect(Collectors.toList());
        v.setPermCodes(codes);
        return v;
    }
}
