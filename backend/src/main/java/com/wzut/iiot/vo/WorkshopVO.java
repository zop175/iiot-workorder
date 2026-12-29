package com.wzut.iiot.vo;

import java.time.LocalDateTime;
import lombok.Data;

/** 车间出参（含设备数） */
@Data
public class WorkshopVO {
    private Long id;
    private String workshopCode;
    private String name;
    private String location;
    private Integer deviceCount;
    private LocalDateTime createdAt;
}
