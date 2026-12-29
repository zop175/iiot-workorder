package com.wzut.iiot.vo;

import java.time.LocalDateTime;
import lombok.Data;

/** 流转日志出参 */
@Data
public class WorkOrderLogVO {
    private Long id;
    private Long orderId;
    private String fromStatus;
    private String toStatus;
    private String action;
    private Long operatorId;
    private String operatorName;
    private String remark;
    private LocalDateTime createdAt;
}
