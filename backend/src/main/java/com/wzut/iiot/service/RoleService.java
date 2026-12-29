package com.wzut.iiot.service;

import com.wzut.iiot.dto.RoleDTO;
import com.wzut.iiot.vo.RoleVO;
import java.util.List;

public interface RoleService {
    List<RoleVO> list();
    RoleVO get(Long id);
    Long create(RoleDTO dto);
    void update(Long id, RoleDTO dto);
    void delete(Long id);
    void assignPermissions(Long id, List<Long> permIds);
}
