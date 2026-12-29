package com.wzut.iiot.controller;

import com.wzut.iiot.annotation.RequirePermission;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.common.R;
import com.wzut.iiot.dto.AssignRoleDTO;
import com.wzut.iiot.dto.UserCreateDTO;
import com.wzut.iiot.dto.UserUpdateDTO;
import com.wzut.iiot.service.UserService;
import com.wzut.iiot.vo.UserVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 用户管理（6 个）：CRUD、禁用/启用、分配角色；权限由 AOP 在后端强制校验 */
@Tag(name = "用户管理 /users")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @RequirePermission("system:user:list")
    @GetMapping
    public R<PageVO<UserVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                  @RequestParam(defaultValue = "10") long pageSize,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer enabled) {
        return R.ok(userService.page(pageNum, pageSize, keyword, enabled));
    }

    @RequirePermission("system:user:list")
    @GetMapping("/{id}")
    public R<UserVO> get(@PathVariable Long id) { return R.ok(userService.get(id)); }

    @RequirePermission("system:user:create")
    @PostMapping
    public R<Long> create(@Valid @RequestBody UserCreateDTO dto) { return R.ok(userService.create(dto)); }

    @RequirePermission("system:user:update")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody UserUpdateDTO dto) {
        userService.update(id, dto); return R.ok();
    }

    @RequirePermission("system:user:delete")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) { userService.delete(id); return R.ok(); }

    @RequirePermission("system:user:assign-role")
    @PutMapping("/{id}/roles")
    public R<Void> assignRoles(@PathVariable Long id, @RequestBody AssignRoleDTO dto) {
        userService.assignRoles(id, dto.getRoleIds()); return R.ok();
    }
}
