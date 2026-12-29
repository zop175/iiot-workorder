package com.wzut.iiot.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/** 设备入参 */
@Data
public class DeviceDTO {
    @NotBlank(message = "设备编号不能为空")
    private String deviceCode;
    @NotBlank(message = "设备名称不能为空")
    private String name;
    private String model;
    @NotNull(message = "所属车间不能为空")
    private Long workshopId;
    private String status;
}
