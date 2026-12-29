package com.wzut.iiot.controller;

import com.wzut.iiot.annotation.RequirePermission;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.common.R;
import com.wzut.iiot.dto.TransitionDTO;
import com.wzut.iiot.dto.WorkOrderCreateDTO;
import com.wzut.iiot.dto.WorkOrderUpdateDTO;
import com.wzut.iiot.service.WorkOrderService;
import com.wzut.iiot.vo.WorkOrderLogVO;
import com.wzut.iiot.vo.WorkOrderVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 业务实体 C：维修工单（10 个），跨角色状态流转 + 数据归属校验 */
@Tag(name = "维修工单 /work-orders")
@RestController
@RequestMapping("/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {
    private final WorkOrderService workOrderService;

    @RequirePermission("workorder:list")
    @GetMapping
    public R<PageVO<WorkOrderVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                       @RequestParam(defaultValue = "10") long pageSize,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(required = false) String faultLevel,
                                       @RequestParam(required = false) Long deviceId,
                                       @RequestParam(defaultValue = "mine") String scope) {
        return R.ok(workOrderService.page(pageNum, pageSize, keyword, status, faultLevel, deviceId, scope));
    }

    @RequirePermission("workorder:list")
    @GetMapping("/{id}")
    public R<WorkOrderVO> get(@PathVariable Long id) { return R.ok(workOrderService.get(id)); }

    @RequirePermission("workorder:create")
    @PostMapping
    public R<WorkOrderVO> create(@Valid @RequestBody WorkOrderCreateDTO dto) { return R.ok(workOrderService.create(dto)); }

    @RequirePermission("workorder:update")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody WorkOrderUpdateDTO dto) {
        workOrderService.update(id, dto); return R.ok();
    }

    @RequirePermission("workorder:delete")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) { workOrderService.delete(id); return R.ok(); }

    @RequirePermission("workorder:approve")
    @PostMapping("/{id}/approve")
    public R<WorkOrderVO> approve(@PathVariable Long id, @RequestBody(required = false) TransitionDTO dto) {
        return R.ok(workOrderService.transition(id, "approve", dto));
    }

    @RequirePermission("workorder:reject")
    @PostMapping("/{id}/reject")
    public R<WorkOrderVO> reject(@PathVariable Long id, @RequestBody(required = false) TransitionDTO dto) {
        return R.ok(workOrderService.transition(id, "reject", dto));
    }

    @RequirePermission("workorder:assign")
    @PostMapping("/{id}/assign")
    public R<WorkOrderVO> assign(@PathVariable Long id, @RequestBody(required = false) TransitionDTO dto) {
        return R.ok(workOrderService.transition(id, "assign", dto == null ? new TransitionDTO() : dto));
    }

    @RequirePermission("workorder:complete")
    @PostMapping("/{id}/complete")
    public R<WorkOrderVO> complete(@PathVariable Long id, @RequestBody(required = false) TransitionDTO dto) {
        return R.ok(workOrderService.transition(id, "complete", dto == null ? new TransitionDTO() : dto));
    }

    @RequirePermission("workorder:list")
    @GetMapping("/{id}/logs")
    public R<List<WorkOrderLogVO>> logs(@PathVariable Long id) { return R.ok(workOrderService.logs(id)); }
}
