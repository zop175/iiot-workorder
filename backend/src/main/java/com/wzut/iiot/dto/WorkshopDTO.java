package com.wzut.iiot.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/** 车间入参 */
@Data
public class WorkshopDTO {
    @NotBlank(message = "车间编号不能为空")
    private String workshopCode;
    @NotBlank(message = "车间名称不能为空")
    private String name;
    private String location;
}
