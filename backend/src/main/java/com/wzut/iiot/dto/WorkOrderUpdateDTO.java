package com.wzut.iiot.dto;

import lombok.Data;

/** 修改工单 */
@Data
public class WorkOrderUpdateDTO {
    private String title;
    private String description;
    private String faultLevel;
}
