# RBAC 设计（对应 README 第 5 节）

## 数据模型（5 张表）

`sys_user` ⟷ `sys_user_role` ⟷ `sys_role` ⟷ `sys_role_permission` ⟷ `sys_permission`（两个多对多，支持一个用户多个角色）。权限粒度到**接口/操作**级别（`module:action`），共 28 条。

## 角色列表

| 角色编码 | 角色名 | 说明 | 演示账号 |
|---|---|---|---|
| `SUPER_ADMIN` | 超级管理员 | 全部 28 项权限，用户/角色/权限管理 | `admin` |
| `MAINTENANCE_MANAGER` | 维修主管 | 审批/驳回/派单/完工、台账、查看全部工单 | `manager`（`tech01` 兼） |
| `OPERATOR` | 车间操作工 | **最低权限角色**，注册默认分配；只读台账 + 自己工单 CRUD | `operator`、`tech01` |

## 「角色 × 权限」矩阵（✓ = 拥有）

| 权限编码 | 对应接口/操作 | SUPER_ADMIN | MAINTENANCE_MANAGER | OPERATOR |
|---|:---:|:---:|:---:|:---:|
| `system:user:list` | GET /users, /users/{id} | ✓ | ✓ | |
| `system:user:create` | POST /users | ✓ | | |
| `system:user:update` | PUT /users/{id} | ✓ | | |
| `system:user:delete` | DELETE /users/{id} | ✓ | | |
| `system:user:assign-role` | PUT /users/{id}/roles | ✓ | | |
| `system:role:list` | GET /roles | ✓ | | |
| `system:role:create` | POST /roles | ✓ | | |
| `system:role:update` | PUT /roles/{id} | ✓ | | |
| `system:role:delete` | DELETE /roles/{id} | ✓ | | |
| `system:role:assign-perm` | PUT /roles/{id}/permissions | ✓ | | |
| `system:perm:list` | GET /permissions | ✓ | | |
| `device:list` | GET /devices | ✓ | ✓ | ✓ |
| `device:create` | POST /devices | ✓ | ✓ | |
| `device:update` | PUT /devices/{id} | ✓ | ✓ | |
| `device:delete` | DELETE /devices/{id} | ✓ | ✓ | |
| `workshop:list` | GET /workshops | ✓ | ✓ | ✓ |
| `workshop:create` | POST /workshops | ✓ | ✓ | |
| `workshop:update` | PUT /workshops/{id} | ✓ | ✓ | |
| `workshop:delete` | DELETE /workshops/{id} | ✓ | ✓ | |
| `workorder:list` | GET /work-orders | ✓ | ✓ | ✓ |
| `workorder:list-all` | GET /work-orders?scope=all | ✓ | ✓ | |
| `workorder:create` | POST /work-orders | ✓ | | ✓ |
| `workorder:update` | PUT /work-orders/{id} | ✓ | | ✓ |
| `workorder:delete` | DELETE /work-orders/{id} | ✓ | | ✓ |
| `workorder:approve` | POST /work-orders/{id}/approve | ✓ | ✓ | |
| `workorder:reject` | POST /work-orders/{id}/reject | ✓ | ✓ | |
| `workorder:assign` | POST /work-orders/{id}/assign | ✓ | ✓ | |
| `workorder:complete` | POST /work-orders/{id}/complete | ✓ | ✓ | |

## 权限校验在代码中的实现位置

| 环节 | 文件 |
|---|---|
| Token 生成/解析、jti、过期 | `security/JwtTokenProvider.java` |
| 黑名单 + 实时联查权限 | `security/JwtAuthenticationFilter.java` + `mapper/UserMapper.java#selectPermCodesByUserId` |
| 401 / 403 统一 JSON | `security/RestAuthEntryPoint.java`、`RestAccessDeniedHandler.java` |
| 自定义注解 | `annotation/RequirePermission.java` |
| **AOP 后端强制校验** | `aspect/PermissionAspect.java` |
| 退出使凭证失效 | `service/impl/AuthServiceImpl.java#logout` |
| 数据归属 | `service/impl/WorkOrderServiceImpl.java#assertOwner` |

**权限实时生效**：`JwtAuthenticationFilter` 在**每次请求**都通过 `UserMapper#selectPermCodesByUserId` 重新联查 5 张 RBAC 表，权限集合不缓存、不写死。管理员调用 `PUT /api/roles/{id}/permissions` 后，该角色用户刷新即按新权限生效（Postman 直接调接口同样立即 200↔403）。

**数据归属**：工单的修改/删除/详情会校验 `reporter_id == 当前用户`，改请求中的 ID 不能越权操作他人数据，返回 403。
