package com.wzut.iiot.controller;

import com.wzut.iiot.annotation.RequirePermission;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.common.R;
import com.wzut.iiot.dto.WorkshopDTO;
import com.wzut.iiot.service.WorkshopService;
import com.wzut.iiot.vo.WorkshopVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 业务实体 A：车间台账（6 个） */
@Tag(name = "车间 /workshops")
@RestController
@RequestMapping("/workshops")
@RequiredArgsConstructor
public class WorkshopController {
    private final WorkshopService workshopService;

    @RequirePermission("workshop:list")
    @GetMapping
    public R<PageVO<WorkshopVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                      @RequestParam(defaultValue = "10") long pageSize) {
        return R.ok(workshopService.page(pageNum, pageSize));
    }

    @RequirePermission("workshop:list")
    @GetMapping("/all")
    public R<List<WorkshopVO>> all() { return R.ok(workshopService.all()); }

    @RequirePermission("workshop:list")
    @GetMapping("/{id}")
    public R<WorkshopVO> get(@PathVariable Long id) { return R.ok(workshopService.get(id)); }

    @RequirePermission("workshop:create")
    @PostMapping
    public R<Long> create(@Valid @RequestBody WorkshopDTO dto) { return R.ok(workshopService.create(dto)); }

    @RequirePermission("workshop:update")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody WorkshopDTO dto) {
        workshopService.update(id, dto); return R.ok();
    }

    @RequirePermission("workshop:delete")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) { workshopService.delete(id); return R.ok(); }
}
