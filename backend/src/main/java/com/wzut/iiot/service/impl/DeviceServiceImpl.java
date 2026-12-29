package com.wzut.iiot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.DeviceDTO;
import com.wzut.iiot.entity.Device;
import com.wzut.iiot.entity.WorkOrder;
import com.wzut.iiot.entity.Workshop;
import com.wzut.iiot.mapper.DeviceMapper;
import com.wzut.iiot.mapper.WorkOrderMapper;
import com.wzut.iiot.mapper.WorkshopMapper;
import com.wzut.iiot.service.DeviceService;
import com.wzut.iiot.vo.DeviceVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 业务实体 B：设备台账 CRUD（3 个筛选条件、校验车间存在、编号唯一） */
@Service
@RequiredArgsConstructor
public class DeviceServiceImpl implements DeviceService {

    private final DeviceMapper deviceMapper;
    private final WorkshopMapper workshopMapper;
    private final WorkOrderMapper workOrderMapper;

    @Override
    public PageVO<DeviceVO> page(long pageNum, long pageSize, String keyword, Long workshopId, String status) {
        LambdaQueryWrapper<Device> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like(Device::getDeviceCode, keyword).or().like(Device::getName, keyword));
        }
        if (workshopId != null) w.eq(Device::getWorkshopId, workshopId);
        if (status != null && !status.isBlank()) w.eq(Device::getStatus, status);
        w.orderByAsc(Device::getId);
        return PageVO.of(deviceMapper.selectPage(new Page<>(pageNum, pageSize), w), this::toVO);
    }

    @Override
    public DeviceVO get(Long id) {
        Device d = deviceMapper.selectById(id);
        if (d == null) throw BusinessException.notFound("设备不存在");
        return toVO(d);
    }

    @Override
    public Long create(DeviceDTO dto) {
        if (workshopMapper.selectById(dto.getWorkshopId()) == null) throw BusinessException.badRequest("所属车间不存在");
        Long c = deviceMapper.selectCount(new LambdaQueryWrapper<Device>().eq(Device::getDeviceCode, dto.getDeviceCode()));
        if (c != null && c > 0) throw BusinessException.conflict("设备编号已存在");
        Device d = new Device();
        copy(dto, d);
        deviceMapper.insert(d);
        return d.getId();
    }

    @Override
    public void update(Long id, DeviceDTO dto) {
        Device d = deviceMapper.selectById(id);
        if (d == null) throw BusinessException.notFound("设备不存在");
        if (dto.getWorkshopId() != null && workshopMapper.selectById(dto.getWorkshopId()) == null) {
            throw BusinessException.badRequest("所属车间不存在");
        }
        copy(dto, d);
        deviceMapper.updateById(d);
    }

    @Override
    public void delete(Long id) {
        if (deviceMapper.selectById(id) == null) throw BusinessException.notFound("设备不存在");
        Long n = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>().eq(WorkOrder::getDeviceId, id));
        if (n != null && n > 0) throw BusinessException.conflict("该设备有关联工单，不能删除");
        deviceMapper.deleteById(id);
    }

    private void copy(DeviceDTO dto, Device d) {
        if (dto.getDeviceCode() != null) d.setDeviceCode(dto.getDeviceCode());
        if (dto.getName() != null) d.setName(dto.getName());
        if (dto.getModel() != null) d.setModel(dto.getModel());
        if (dto.getWorkshopId() != null) d.setWorkshopId(dto.getWorkshopId());
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) d.setStatus(dto.getStatus());
    }

    private DeviceVO toVO(Device d) {
        DeviceVO v = new DeviceVO();
        v.setId(d.getId()); v.setDeviceCode(d.getDeviceCode()); v.setName(d.getName()); v.setModel(d.getModel());
        v.setWorkshopId(d.getWorkshopId()); v.setStatus(d.getStatus()); v.setCreatedAt(d.getCreatedAt());
        Workshop w = workshopMapper.selectById(d.getWorkshopId());
        if (w != null) v.setWorkshopName(w.getName());
        return v;
    }
}
