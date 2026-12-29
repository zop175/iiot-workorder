package com.wzut.iiot.common;

import java.util.List;

/** 工单状态机：合法跳转集中在这里，非法跳转由 WorkOrderServiceImpl 返回 409 */
public enum OrderStatus {
    PENDING("待审批"),
    APPROVED("已审批"),
    IN_PROGRESS("维修中"),
    COMPLETED("已完成"),
    REJECTED("已驳回");

    private final String label;
    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }

    public List<OrderStatus> allowedTargets() {
        return switch (this) {
            case PENDING -> List.of(APPROVED, REJECTED);
            case APPROVED -> List.of(IN_PROGRESS);
            case IN_PROGRESS -> List.of(COMPLETED);
            default -> List.of();   // COMPLETED / REJECTED 为终态
        };
    }

    public boolean canTo(OrderStatus target) { return allowedTargets().contains(target); }

    public static OrderStatus of(String name) {
        for (OrderStatus s : values()) if (s.name().equalsIgnoreCase(name)) return s;
        throw BusinessException.badRequest("未知工单状态: " + name);
    }

    public String illegalMessage(OrderStatus target) {
        return "非法状态跳转: " + this.name() + "(" + label + ") -> "
                + target.name() + "(" + target.label + ")，允许的目标状态: " + allowedTargets();
    }
}
