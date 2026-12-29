package com.wzut.iiot.controller;

import com.wzut.iiot.annotation.RequirePermission;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.common.R;
import com.wzut.iiot.dto.DeviceDTO;
import com.wzut.iiot.service.DeviceService;
import com.wzut.iiot.vo.DeviceVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 业务实体 B：设备台账（5 个，含 3 个筛选条件） */
@Tag(name = "设备 /devices")
@RestController
@RequestMapping("/devices")
@RequiredArgsConstructor
public class DeviceController {
    private final DeviceService deviceService;

    @RequirePermission("device:list")
    @GetMapping
    public R<PageVO<DeviceVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                    @RequestParam(defaultValue = "10") long pageSize,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) Long workshopId,
                                    @RequestParam(required = false) String status) {
        return R.ok(deviceService.page(pageNum, pageSize, keyword, workshopId, status));
    }

    @RequirePermission("device:list")
    @GetMapping("/{id}")
    public R<DeviceVO> get(@PathVariable Long id) { return R.ok(deviceService.get(id)); }

    @RequirePermission("device:create")
    @PostMapping
    public R<Long> create(@Valid @RequestBody DeviceDTO dto) { return R.ok(deviceService.create(dto)); }

    @RequirePermission("device:update")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody DeviceDTO dto) {
        deviceService.update(id, dto); return R.ok();
    }

    @RequirePermission("device:delete")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) { deviceService.delete(id); return R.ok(); }
}
