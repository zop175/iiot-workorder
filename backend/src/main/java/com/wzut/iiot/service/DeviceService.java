package com.wzut.iiot.service;

import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.DeviceDTO;
import com.wzut.iiot.vo.DeviceVO;

public interface DeviceService {
    PageVO<DeviceVO> page(long pageNum, long pageSize, String keyword, Long workshopId, String status);
    DeviceVO get(Long id);
    Long create(DeviceDTO dto);
    void update(Long id, DeviceDTO dto);
    void delete(Long id);
}
