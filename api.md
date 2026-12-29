# 接口文档（完整接口列表，共 38 个）

- 基地址：`http://localhost:8080/api`
- Swagger UI：<http://localhost:8080/api/swagger-ui.html> ｜ OpenAPI JSON：<http://localhost:8080/api/v3/api-docs>
- 除 `/auth/register`、`/auth/login` 外，所有接口需在请求头携带 `Authorization: Bearer <token>`。
- 统一返回：`{ "code": 200, "message": "...", "data": ..., "timestamp": ... }`。
- 权限列即 Controller 方法上 `@RequirePermission` 的值，由 `aspect/PermissionAspect.java` 在后端强制校验，缺失返回 **403**。

## 1. 认证 `/auth`（4）

| 方法 | 路径 | 权限 | 说明 | 主要入参 |
|---|---|---|---|---|
| POST | `/auth/register` | 公开 | 注册，新用户默认 `OPERATOR`；用户名/邮箱唯一性、密码≥6 位含字母数字由后端校验 | `{username,password,realName?,email?}` |
| POST | `/auth/login` | 公开 | 登录，返回 JWT（含 jti、uid、2h 过期）；失败统一提示「用户名或密码错误」 | `{username,password}` |
| POST | `/auth/logout` | 登录 | 退出登录，把 jti 写入 `token_blacklist`，旧 Token 之后调用返回 401 | Header: Authorization |
| GET | `/auth/me` | 登录 | 当前用户的角色和权限列表（实时联查数据库） | — |

## 2. 用户管理 `/users`（6）

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/users?pageNum&pageSize&keyword&enabled` | `system:user:list` | 服务端分页 + 用户名/姓名模糊搜索 + 启用状态筛选 |
| GET | `/users/{id}` | `system:user:list` | 用户详情（返回 `UserVO`，无 password） |
| POST | `/users` | `system:user:create` | 新增用户（密码 BCrypt 存储） |
| PUT | `/users/{id}` | `system:user:update` | 修改姓名/邮箱、**禁用/启用** |
| DELETE | `/users/{id}` | `system:user:delete` | 删除用户（有关联工单则 409） |
| PUT | `/users/{id}/roles` | `system:user:assign-role` | 分配角色（全量覆盖，`{roleIds:[...]}`） |

## 3. 角色与权限 `/roles`、`/permissions`（7）

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/roles` | `system:role:list` | 角色列表（含 `permIds` / `permCodes`） |
| GET | `/roles/{id}` | `system:role:list` | 角色详情 |
| POST | `/roles` | `system:role:create` | 新增角色 |
| PUT | `/roles/{id}` | `system:role:update` | 修改角色名称/说明 |
| DELETE | `/roles/{id}` | `system:role:delete` | 删除角色（已分配给用户则 409） |
| PUT | `/roles/{id}/permissions` | `system:role:assign-perm` | **分配权限（全量覆盖）**，改完用户刷新即生效 |
| GET | `/permissions` | `system:perm:list` | 权限清单（28 条，接口/操作级） |

## 4. 车间 `/workshops`（6）

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/workshops?pageNum&pageSize` | `workshop:list` | 分页列表（含设备数 `deviceCount`） |
| GET | `/workshops/all` | `workshop:list` | 全部车间（下拉用） |
| GET | `/workshops/{id}` | `workshop:list` | 详情 |
| POST | `/workshops` | `workshop:create` | 新增 |
| PUT | `/workshops/{id}` | `workshop:update` | 修改 |
| DELETE | `/workshops/{id}` | `workshop:delete` | 删除（其下仍有设备则 409） |

## 5. 设备 `/devices`（5）

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/devices?pageNum&pageSize&keyword&workshopId&status` | `device:list` | 服务端分页 + 3 个筛选条件；VO 含车间名 |
| GET | `/devices/{id}` | `device:list` | 详情 |
| POST | `/devices` | `device:create` | 新增（校验车间存在、编号唯一） |
| PUT | `/devices/{id}` | `device:update` | 修改 |
| DELETE | `/devices/{id}` | `device:delete` | 删除（有关联工单则 409） |

## 6. 维修工单 `/work-orders`（10）

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/work-orders?pageNum&pageSize&keyword&status&faultLevel&deviceId&scope` | `workorder:list` | 服务端分页 + 4 个筛选；`scope=mine`(默认)/`all`，`all` 需 `workorder:list-all`，普通用户强制只看自己数据 |
| GET | `/work-orders/{id}` | `workorder:list` | 详情（含数据归属校验） |
| POST | `/work-orders` | `workorder:create` | 操作工提交报修，初始 `PENDING`，`reporterId` 取当前登录用户（前端无法伪造），写流转日志 |
| PUT | `/work-orders/{id}` | `workorder:update` | 修改（仅 PENDING 且数据归属通过） |
| DELETE | `/work-orders/{id}` | `workorder:delete` | 删除（仅 PENDING 且数据归属通过） |
| POST | `/work-orders/{id}/approve` | `workorder:approve` | 主管审批 `PENDING → APPROVED` |
| POST | `/work-orders/{id}/reject` | `workorder:reject` | 主管驳回 `PENDING → REJECTED` |
| POST | `/work-orders/{id}/assign` | `workorder:assign` | 主管派单 `APPROVED → IN_PROGRESS`，`{assigneeId, remark}` |
| POST | `/work-orders/{id}/complete` | `workorder:complete` | 完工 `IN_PROGRESS → COMPLETED` |
| GET | `/work-orders/{id}/logs` | `workorder:list` | 状态流转日志（每步操作人、动作、状态变化、备注、时间） |

**状态流转约束**（`common/OrderStatus.java`，非法跳转返回 409）：

| 当前状态 | 允许的目标状态 |
|---|---|
| `PENDING` | `APPROVED`、`REJECTED` |
| `APPROVED` | `IN_PROGRESS` |
| `IN_PROGRESS` | `COMPLETED` |
| `COMPLETED` / `REJECTED` | 终态，不可再流转 |

## 7. 状态码

| code | 含义 | 触发示例 |
|---|---|---|
| 200 | 成功 | 正常调用 |
| 400 | 参数错误 | `@Valid` 校验失败、密码不符合规则 |
| 401 | 未登录 / 凭证失效 | 无 Token、Token 过期/篡改、**退出后使用旧 Token**、账号被禁用 |
| 403 | 无权限 | 缺少 `@RequirePermission` 指定权限、数据归属校验失败、`scope=all` 越权 |
| 404 | 资源不存在 | id 不存在 |
| 409 | 资源冲突 | 用户名重复、非法状态跳转、删除有关联数据的记录 |
| 500 | 服务器内部错误 | 兜底，仅服务端记日志，不返回堆栈 |

## 8. curl 快速示例

```bash
# 登录
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
     -d '{"username":"operator","password":"Operator@123"}'

# 带 Token 查工单
curl http://localhost:8080/api/work-orders?pageNum=1\&pageSize=10 \
     -H "Authorization: Bearer <token>"

# 越权演示：operator 调用用户管理接口 -> 403
curl http://localhost:8080/api/users -H "Authorization: Bearer <operator-token>"
```

更多演示脚本见 [demo.md](demo.md)。
