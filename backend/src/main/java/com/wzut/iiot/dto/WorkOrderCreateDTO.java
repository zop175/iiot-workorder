package com.wzut.iiot.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/** 提交报修（reporterId 取当前登录用户，前端不能伪造） */
@Data
public class WorkOrderCreateDTO {
    @NotBlank(message = "报修标题不能为空")
    private String title;
    private String description;
    @NotNull(message = "报修设备不能为空")
    private Long deviceId;
    private String faultLevel;
}
