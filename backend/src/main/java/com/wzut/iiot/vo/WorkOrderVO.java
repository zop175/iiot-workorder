package com.wzut.iiot.vo;

import java.time.LocalDateTime;
import lombok.Data;

/** 工单出参（含关联名称，不含实体） */
@Data
public class WorkOrderVO {
    private Long id;
    private String orderNo;
    private String title;
    private String description;
    private Long deviceId;
    private String deviceName;
    private String workshopName;
    private Long reporterId;
    private String reporterName;
    private Long assigneeId;
    private String assigneeName;
    private String status;
    private String faultLevel;
    private String approveRemark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
