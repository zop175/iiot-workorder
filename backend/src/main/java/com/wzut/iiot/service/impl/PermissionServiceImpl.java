package com.wzut.iiot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wzut.iiot.entity.SysPermission;
import com.wzut.iiot.mapper.PermissionMapper;
import com.wzut.iiot.service.PermissionService;
import com.wzut.iiot.vo.PermissionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {
    private final PermissionMapper permissionMapper;

    @Override
    public List<PermissionVO> list() {
        return permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>().orderByAsc(SysPermission::getId))
                .stream().map(p -> {
                    PermissionVO v = new PermissionVO();
                    v.setId(p.getId()); v.setPermCode(p.getPermCode());
                    v.setPermName(p.getPermName()); v.setModule(p.getModule());
                    return v;
                }).toList();
    }
}
