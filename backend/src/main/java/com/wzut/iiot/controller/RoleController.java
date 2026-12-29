package com.wzut.iiot.controller;

import com.wzut.iiot.annotation.RequirePermission;
import com.wzut.iiot.common.R;
import com.wzut.iiot.dto.AssignPermDTO;
import com.wzut.iiot.dto.RoleDTO;
import com.wzut.iiot.service.RoleService;
import com.wzut.iiot.vo.RoleVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 角色管理（6 个）：分配权限后用户刷新即生效 */
@Tag(name = "角色 /roles")
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleController {
    private final RoleService roleService;

    @RequirePermission("system:role:list")
    @GetMapping
    public R<List<RoleVO>> list() { return R.ok(roleService.list()); }

    @RequirePermission("system:role:list")
    @GetMapping("/{id}")
    public R<RoleVO> get(@PathVariable Long id) { return R.ok(roleService.get(id)); }

    @RequirePermission("system:role:create")
    @PostMapping
    public R<Long> create(@Valid @RequestBody RoleDTO dto) { return R.ok(roleService.create(dto)); }

    @RequirePermission("system:role:update")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody RoleDTO dto) {
        roleService.update(id, dto); return R.ok();
    }

    @RequirePermission("system:role:delete")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) { roleService.delete(id); return R.ok(); }

    @RequirePermission("system:role:assign-perm")
    @PutMapping("/{id}/permissions")
    public R<Void> assignPermissions(@PathVariable Long id, @RequestBody AssignPermDTO dto) {
        roleService.assignPermissions(id, dto.getPermIds()); return R.ok();
    }
}
