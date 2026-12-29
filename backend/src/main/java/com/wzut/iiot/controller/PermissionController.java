package com.wzut.iiot.controller;

import com.wzut.iiot.annotation.RequirePermission;
import com.wzut.iiot.common.R;
import com.wzut.iiot.service.PermissionService;
import com.wzut.iiot.vo.PermissionVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 权限清单（1 个，共 28 条接口级权限） */
@Tag(name = "权限 /permissions")
@RestController
@RequestMapping("/permissions")
@RequiredArgsConstructor
public class PermissionController {
    private final PermissionService permissionService;

    @RequirePermission("system:perm:list")
    @GetMapping
    public R<List<PermissionVO>> list() { return R.ok(permissionService.list()); }
}
