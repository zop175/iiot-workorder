package com.wzut.iiot.vo;

import java.time.LocalDateTime;
import lombok.Data;

/** 设备出参（含车间名） */
@Data
public class DeviceVO {
    private Long id;
    private String deviceCode;
    private String name;
    private String model;
    private Long workshopId;
    private String workshopName;
    private String status;
    private LocalDateTime createdAt;
}
