package com.wzut.iiot.dto;

import java.util.List;
import lombok.Data;

/** 给角色分配权限（全量覆盖，改完即时生效） */
@Data
public class AssignPermDTO {
    private List<Long> permIds;
}
