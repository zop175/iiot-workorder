package com.wzut.iiot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.WorkshopDTO;
import com.wzut.iiot.entity.Device;
import com.wzut.iiot.entity.Workshop;
import com.wzut.iiot.mapper.DeviceMapper;
import com.wzut.iiot.mapper.WorkshopMapper;
import com.wzut.iiot.service.WorkshopService;
import com.wzut.iiot.vo.WorkshopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 业务实体 A：车间台账 CRUD（含设备数统计、删除前关联检查） */
@Service
@RequiredArgsConstructor
public class WorkshopServiceImpl implements WorkshopService {

    private final WorkshopMapper workshopMapper;
    private final DeviceMapper deviceMapper;

    @Override
    public PageVO<WorkshopVO> page(long pageNum, long pageSize) {
        Page<Workshop> p = workshopMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Workshop>().orderByAsc(Workshop::getId));
        return PageVO.of(p, this::toVO);
    }

    @Override
    public List<WorkshopVO> all() {
        return workshopMapper.selectList(new LambdaQueryWrapper<Workshop>().orderByAsc(Workshop::getId))
                .stream().map(this::toVO).toList();
    }

    @Override
    public WorkshopVO get(Long id) {
        Workshop w = workshopMapper.selectById(id);
        if (w == null) throw BusinessException.notFound("车间不存在");
        return toVO(w);
    }

    @Override
    public Long create(WorkshopDTO dto) {
        Long c = workshopMapper.selectCount(new LambdaQueryWrapper<Workshop>().eq(Workshop::getWorkshopCode, dto.getWorkshopCode()));
        if (c != null && c > 0) throw BusinessException.conflict("车间编号已存在");
        Workshop w = new Workshop();
        w.setWorkshopCode(dto.getWorkshopCode()); w.setName(dto.getName()); w.setLocation(dto.getLocation());
        workshopMapper.insert(w);
        return w.getId();
    }

    @Override
    public void update(Long id, WorkshopDTO dto) {
        Workshop w = workshopMapper.selectById(id);
        if (w == null) throw BusinessException.notFound("车间不存在");
        w.setName(dto.getName());
        if (dto.getLocation() != null) w.setLocation(dto.getLocation());
        workshopMapper.updateById(w);
    }

    @Override
    public void delete(Long id) {
        if (workshopMapper.selectById(id) == null) throw BusinessException.notFound("车间不存在");
        Long n = deviceMapper.selectCount(new LambdaQueryWrapper<Device>().eq(Device::getWorkshopId, id));
        if (n != null && n > 0) throw BusinessException.conflict("该车间下仍有设备，不能删除");
        workshopMapper.deleteById(id);
    }

    private WorkshopVO toVO(Workshop w) {
        WorkshopVO v = new WorkshopVO();
        v.setId(w.getId()); v.setWorkshopCode(w.getWorkshopCode()); v.setName(w.getName());
        v.setLocation(w.getLocation()); v.setCreatedAt(w.getCreatedAt());
        Long n = deviceMapper.selectCount(new LambdaQueryWrapper<Device>().eq(Device::getWorkshopId, w.getId()));
        v.setDeviceCount(n == null ? 0 : n.intValue());
        return v;
    }
}
