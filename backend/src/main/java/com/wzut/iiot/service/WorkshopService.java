package com.wzut.iiot.service;

import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.WorkshopDTO;
import com.wzut.iiot.vo.WorkshopVO;
import java.util.List;

public interface WorkshopService {
    PageVO<WorkshopVO> page(long pageNum, long pageSize);
    List<WorkshopVO> all();
    WorkshopVO get(Long id);
    Long create(WorkshopDTO dto);
    void update(Long id, WorkshopDTO dto);
    void delete(Long id);
}
