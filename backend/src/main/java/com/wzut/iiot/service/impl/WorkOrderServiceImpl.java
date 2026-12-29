package com.wzut.iiot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.OrderStatus;
import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.TransitionDTO;
import com.wzut.iiot.dto.WorkOrderCreateDTO;
import com.wzut.iiot.dto.WorkOrderUpdateDTO;
import com.wzut.iiot.entity.*;
import com.wzut.iiot.mapper.*;
import com.wzut.iiot.service.WorkOrderService;
import com.wzut.iiot.util.SecurityUtils;
import com.wzut.iiot.vo.WorkOrderLogVO;
import com.wzut.iiot.vo.WorkOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * 业务实体 C：维修工单。
 * 跨角色状态流转（状态机 OrderStatus）、数据归属校验（防水平越权）、服务端分页 + 4 个筛选条件。
 */
@Service
@RequiredArgsConstructor
public class WorkOrderServiceImpl implements WorkOrderService {

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderLogMapper logMapper;
    private final DeviceMapper deviceMapper;
    private final WorkshopMapper workshopMapper;
    private final UserMapper userMapper;

    // ---------------------------------------------------------------- 列表
    @Override
    public PageVO<WorkOrderVO> page(long pageNum, long pageSize, String keyword, String status,
                                    String faultLevel, Long deviceId, String scope) {
        LambdaQueryWrapper<WorkOrder> w = new LambdaQueryWrapper<>();
        if ("all".equalsIgnoreCase(scope)) {
            // scope=all 需 workorder:list-all，Service 内二次校验（不只靠前端）
            if (!SecurityUtils.hasPermission("workorder:list-all")) {
                throw BusinessException.forbidden("只能查看自己的工单，缺少权限: workorder:list-all");
            }
        } else {
            // 普通用户强制只看自己的数据
            w.eq(WorkOrder::getReporterId, SecurityUtils.userId());
        }
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like(WorkOrder::getTitle, keyword).or().like(WorkOrder::getOrderNo, keyword));
        }
        if (status != null && !status.isBlank()) w.eq(WorkOrder::getStatus, status);
        if (faultLevel != null && !faultLevel.isBlank()) w.eq(WorkOrder::getFaultLevel, faultLevel);
        if (deviceId != null) w.eq(WorkOrder::getDeviceId, deviceId);
        w.orderByDesc(WorkOrder::getId);
        return PageVO.of(workOrderMapper.selectPage(new Page<>(pageNum, pageSize), w), this::toVO);
    }

    // ---------------------------------------------------------------- 详情 / CRUD
    @Override
    public WorkOrderVO get(Long id) { return toVO(require(id)); }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO create(WorkOrderCreateDTO dto) {
        if (deviceMapper.selectById(dto.getDeviceId()) == null) throw BusinessException.badRequest("报修设备不存在");
        WorkOrder o = new WorkOrder();
        o.setOrderNo(nextOrderNo());
        o.setTitle(dto.getTitle());
        o.setDescription(dto.getDescription());
        o.setDeviceId(dto.getDeviceId());
        o.setReporterId(SecurityUtils.userId());   // 取当前登录用户，前端无法伪造
        o.setStatus(OrderStatus.PENDING.name());
        o.setFaultLevel(dto.getFaultLevel() == null || dto.getFaultLevel().isBlank() ? "MEDIUM" : dto.getFaultLevel());
        o.setCreatedAt(LocalDateTime.now());
        o.setUpdatedAt(LocalDateTime.now());
        workOrderMapper.insert(o);
        writeLog(o.getId(), null, OrderStatus.PENDING.name(), "CREATE", "提交报修");
        return toVO(o);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, WorkOrderUpdateDTO dto) {
        WorkOrder o = require(id);
        assertOwner(o);
        if (!OrderStatus.PENDING.name().equals(o.getStatus())) {
            throw BusinessException.conflict("只有待审批(PENDING)工单可以修改");
        }
        if (dto.getTitle() != null) o.setTitle(dto.getTitle());
        if (dto.getDescription() != null) o.setDescription(dto.getDescription());
        if (dto.getFaultLevel() != null) o.setFaultLevel(dto.getFaultLevel());
        o.setUpdatedAt(LocalDateTime.now());
        workOrderMapper.updateById(o);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        WorkOrder o = require(id);
        assertOwner(o);
        if (!OrderStatus.PENDING.name().equals(o.getStatus())) {
            throw BusinessException.conflict("只有待审批(PENDING)工单可以删除");
        }
        workOrderMapper.deleteById(id);   // work_order_log 外键 ON DELETE CASCADE
    }

    // ---------------------------------------------------------------- 状态流转
    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO transition(Long id, String action, TransitionDTO dto) {
        WorkOrder o = require(id);
        OrderStatus current = OrderStatus.of(o.getStatus());
        OrderStatus target = switch (action) {
            case "approve"  -> OrderStatus.APPROVED;
            case "reject"   -> OrderStatus.REJECTED;
            case "assign"   -> OrderStatus.IN_PROGRESS;
            case "complete" -> OrderStatus.COMPLETED;
            default -> throw BusinessException.badRequest("未知的流转动作: " + action);
        };
        if (!current.canTo(target)) throw BusinessException.conflict(current.illegalMessage(target));

        if ("assign".equals(action)) {
            if (dto == null || dto.getAssigneeId() == null) throw BusinessException.badRequest("派单必须指定处理人(assigneeId)");
            if (userMapper.selectById(dto.getAssigneeId()) == null) throw BusinessException.badRequest("指定的处理人不存在");
            o.setAssigneeId(dto.getAssigneeId());
        }
        if ("approve".equals(action) || "reject".equals(action)) {
            if (dto != null) o.setApproveRemark(dto.getRemark());
        }
        o.setStatus(target.name());
        o.setUpdatedAt(LocalDateTime.now());
        workOrderMapper.updateById(o);
        writeLog(o.getId(), current.name(), target.name(), action.toUpperCase(),
                dto == null ? null : dto.getRemark());
        return toVO(o);
    }

    @Override
    public List<WorkOrderLogVO> logs(Long id) {
        WorkOrder o = require(id);
        assertOwner(o);
        return logMapper.selectList(new LambdaQueryWrapper<WorkOrderLog>()
                        .eq(WorkOrderLog::getOrderId, id).orderByAsc(WorkOrderLog::getId))
                .stream().map(l -> {
                    WorkOrderLogVO v = new WorkOrderLogVO();
                    v.setId(l.getId()); v.setOrderId(l.getOrderId());
                    v.setFromStatus(l.getFromStatus()); v.setToStatus(l.getToStatus());
                    v.setAction(l.getAction()); v.setOperatorId(l.getOperatorId());
                    v.setRemark(l.getRemark()); v.setCreatedAt(l.getCreatedAt());
                    if (l.getOperatorId() != null) {
                        SysUser u = userMapper.selectById(l.getOperatorId());
                        if (u != null) v.setOperatorName(u.getRealName() != null ? u.getRealName() : u.getUsername());
                    }
                    return v;
                }).toList();
    }

    // ---------------------------------------------------------------- 内部方法
    private WorkOrder require(Long id) {
        WorkOrder o = workOrderMapper.selectById(id);
        if (o == null) throw BusinessException.notFound("工单不存在");
        return o;
    }

    /** 数据归属校验（防水平越权）：改请求中的 ID 也不能操作他人数据 */
    private void assertOwner(WorkOrder o) {
        if (SecurityUtils.hasPermission("workorder:list-all")) return;   // 主管/管理员可管理全部工单
        Long uid = SecurityUtils.userId();
        if (!Objects.equals(o.getReporterId(), uid) && !Objects.equals(o.getAssigneeId(), uid)) {
            throw BusinessException.forbidden("只能操作自己的数据，无权访问他人工单");
        }
    }

    private void writeLog(Long orderId, String from, String to, String action, String remark) {
        WorkOrderLog l = new WorkOrderLog();
        l.setOrderId(orderId); l.setFromStatus(from); l.setToStatus(to);
        l.setAction(action); l.setOperatorId(SecurityUtils.userId());
        l.setRemark(remark); l.setCreatedAt(LocalDateTime.now());
        logMapper.insert(l);
    }

    private String nextOrderNo() {
        Long n = workOrderMapper.selectCount(null);
        return "WO-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + String.format("%04d", (n == null ? 0 : n) + 1);
    }

    private WorkOrderVO toVO(WorkOrder o) {
        WorkOrderVO v = new WorkOrderVO();
        v.setId(o.getId()); v.setOrderNo(o.getOrderNo()); v.setTitle(o.getTitle());
        v.setDescription(o.getDescription()); v.setDeviceId(o.getDeviceId());
        v.setReporterId(o.getReporterId()); v.setAssigneeId(o.getAssigneeId());
        v.setStatus(o.getStatus()); v.setFaultLevel(o.getFaultLevel());
        v.setApproveRemark(o.getApproveRemark()); v.setCreatedAt(o.getCreatedAt()); v.setUpdatedAt(o.getUpdatedAt());
        Device d = deviceMapper.selectById(o.getDeviceId());
        if (d != null) {
            v.setDeviceName(d.getName());
            Workshop w = workshopMapper.selectById(d.getWorkshopId());
            if (w != null) v.setWorkshopName(w.getName());
        }
        SysUser r = userMapper.selectById(o.getReporterId());
        if (r != null) v.setReporterName(r.getRealName() != null ? r.getRealName() : r.getUsername());
        if (o.getAssigneeId() != null) {
            SysUser a = userMapper.selectById(o.getAssigneeId());
            if (a != null) v.setAssigneeName(a.getRealName() != null ? a.getRealName() : a.getUsername());
        }
        return v;
    }
}
