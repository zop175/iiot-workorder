package com.wzut.iiot.dto;

import lombok.Data;

/** 审批 / 驳回 / 派单 / 完工 的通用入参 */
@Data
public class TransitionDTO {
    private Long assigneeId;
    private String remark;
}
