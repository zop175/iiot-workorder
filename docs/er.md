# 数据库设计：ER 图与表结构（对应 README 第 6 节）

## ER 图

```mermaid
erDiagram
    sys_user ||--o{ sys_user_role : "拥有"
    sys_role ||--o{ sys_user_role : "被分配"
    sys_role ||--o{ sys_role_permission : "拥有"
    sys_permission ||--o{ sys_role_permission : "被分配"
    workshop ||--o{ device : "1:N 车间-设备"
    device ||--o{ work_order : "1:N 设备-工单"
    sys_user ||--o{ work_order : "1:N 报修人 reporter_id"
    sys_user ||--o{ work_order : "1:N 处理人 assignee_id"
    work_order ||--o{ work_order_log : "1:N 流转日志"

    sys_user { BIGINT id PK; VARCHAR username UK; VARCHAR password "BCrypt"; TINYINT enabled }
    sys_role { BIGINT id PK; VARCHAR role_code UK }
    sys_permission { BIGINT id PK; VARCHAR perm_code UK }
    sys_user_role { BIGINT user_id FK; BIGINT role_id FK }
    sys_role_permission { BIGINT role_id FK; BIGINT perm_id FK }
    workshop { BIGINT id PK; VARCHAR workshop_code UK }
    device { BIGINT id PK; VARCHAR device_code UK; BIGINT workshop_id FK }
    work_order { BIGINT id PK; VARCHAR order_no UK; BIGINT device_id FK; BIGINT reporter_id FK; VARCHAR status }
    work_order_log { BIGINT id PK; BIGINT order_id FK }
    token_blacklist { BIGINT id PK; VARCHAR jti UK }
```

## 表用途说明（共 10 张，≥ 8）

| # | 表名 | 用途 | 关键约束 |
|---|---|---|---|
| 1 | `sys_user` | 用户；密码 BCrypt 加盐哈希 | `username`/`email` 唯一，主键 |
| 2 | `sys_role` | 角色（3 个内置角色） | `role_code` 唯一 |
| 3 | `sys_permission` | 接口/操作级权限（28 条） | `perm_code` 唯一 |
| 4 | `sys_user_role` | 用户-角色多对多 | `(user_id,role_id)` 唯一 + 2 外键 |
| 5 | `sys_role_permission` | 角色-权限多对多 | `(role_id,perm_id)` 唯一 + 2 外键 |
| 6 | `workshop` | 业务实体 A：车间/产线 | `workshop_code` 唯一，`created_at/updated_at` |
| 7 | `device` | 业务实体 B：设备台账 | `device_code` 唯一，`workshop_id` 外键，时间戳 |
| 8 | `work_order` | 业务实体 C：维修工单（状态流转） | `order_no` 唯一，3 外键，时间戳 |
| 9 | `work_order_log` | 状态流转日志 | `order_id` 外键 + 级联删除 |
| 10 | `token_blacklist` | 退出登录的 JWT 黑名单 | `jti` 唯一 |

业务表均含 `created_at / updated_at`，由 `config/MyMetaObjectHandler.java` 自动填充（数据库亦设默认值）。
建表脚本 `db/schema.sql` 一键建库；种子数据 `db/data.sql` 含每角色演示账号、28 条权限、3 车间、6 设备、5 工单、12 条流转日志。

## 状态机

```mermaid
stateDiagram-v2
    [*] --> PENDING: 操作工提交报修 (workorder:create)
    PENDING --> APPROVED: 维修主管审批 (workorder:approve)
    PENDING --> REJECTED: 维修主管驳回 (workorder:reject)
    APPROVED --> IN_PROGRESS: 维修主管派单 (workorder:assign)
    IN_PROGRESS --> COMPLETED: 处理人/主管完工 (workorder:complete)
    COMPLETED --> [*]
    REJECTED --> [*]
```

合法规则集中在 `common/OrderStatus.java`，流转统一入口 `WorkOrderServiceImpl#transition`，非法跳转返回 409 并提示允许的目标状态，每步写入 `work_order_log`。
