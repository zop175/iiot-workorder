package com.wzut.iiot.service;

import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.TransitionDTO;
import com.wzut.iiot.dto.WorkOrderCreateDTO;
import com.wzut.iiot.dto.WorkOrderUpdateDTO;
import com.wzut.iiot.vo.WorkOrderLogVO;
import com.wzut.iiot.vo.WorkOrderVO;
import java.util.List;

public interface WorkOrderService {
    PageVO<WorkOrderVO> page(long pageNum, long pageSize, String keyword, String status,
                             String faultLevel, Long deviceId, String scope);
    WorkOrderVO get(Long id);
    WorkOrderVO create(WorkOrderCreateDTO dto);
    void update(Long id, WorkOrderUpdateDTO dto);
    void delete(Long id);
    WorkOrderVO transition(Long id, String action, TransitionDTO dto);
    List<WorkOrderLogVO> logs(Long id);
}
