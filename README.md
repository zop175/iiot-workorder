# 工业设备运维工单管理系统（IIoT Equipment Maintenance Work Order System）

> 课程：工业互联网应用系统后端技术 ｜ 考试形式：课程设计（开放性考试）  
> 技术栈：Vue 3 + Spring Boot 3.2.5 + Spring Security + JWT + MyBatis-Plus + MySQL

---

## 1. 项目简介

**题目名称**：工业设备运维工单管理系统

**解决什么问题**：离散制造车间的设备报修长期靠纸质工单和口头传递，存在流转慢、状态不透明、谁批谁修说不清、越权改单等问题。本系统把「操作工报修 → 维修主管审批/驳回 → 派单 → 维修完工」这条跨角色流程线上化，并配套设备台账、车间台账与 RBAC 权限体系，使每个动作都有权限约束、有状态机约束、有日志可追溯。

**目标用户**：

| 用户    | 诉求                           |
| ----- | ---------------------------- |
| 车间操作工 | 提交报修、跟踪自己工单的处理进度             |
| 维修主管  | 审批/驳回、派单指定处理人、标记完工、维护设备与车间台账 |
| 超级管理员 | 管理用户、角色与接口级权限，配置谁能做什么        |

---

## 2. 信息表

| 姓名  | 学号                        | 负责模块                   | 主要文件/目录                                                              |
| --- | ------------------------- | ---------------------- | -------------------------------------------------------------------- |
| 阮馨怡 | 24219111302（24 计算机科学与技术） | 全部后端 + 前端演示 + 数据库 + 文档 | `backend/src/main/java/com/wzut/iiot/`、`db/`、`frontend/src/`、`docs/` |

> 说明：本项目由单人完成，无小组分工；如为小组作业请按实际成员补充行。

**后端包结构（严格 MVC 分层）**

```
com.wzut.iiot
├── controller/    接口层：只做参数接收与返回，方法上打 @RequirePermission
├── service/       业务层：接口 + impl，事务、状态流转、数据归属校验
├── mapper/        数据层：MyBatis-Plus BaseMapper + @Select 联查
├── entity/        数据库实体（@TableName），绝不直接返回前端
├── dto/           入参对象（@Valid + Bean Validation）
├── vo/            出参对象（UserVO 刻意不含 password）
├── security/      JWT 生成/解析、过滤器链主体、401/403 统一响应
├── annotation/    自定义 @RequirePermission
├── aspect/        PermissionAspect：后端强制权限校验（AOP）
├── config/        SecurityConfig / MybatisPlusConfig / OpenApiConfig / JacksonConfig
├── common/        R 统一返回、全局异常处理、分页封装、状态机枚举
└── util/          SecurityUtils
```

---

## 3. 技术栈（含版本号）

| 层次       | 框架 / 工具                                                       | 版本            |
| -------- | ------------------------------------------------------------- | ------------- |
| JDK      | OpenJDK (Zulu)                                                | 17.0.21.1     |
| 后端       | Spring Boot                                                   | 3.2.5         |
| 安全       | Spring Security（含 `spring-security-crypto` BCrypt）            | 6.2.x（随 Boot） |
| ORM      | MyBatis-Plus（`mybatis-plus-spring-boot3-starter`）             | 3.5.7         |
| 数据库      | MySQL（驱动 `mysql-connector-j` 8.x；兼容 MySQL 5.5+）               | 8.0 推荐        |
| JWT      | jjwt (api / impl / jackson)                                   | 0.12.5        |
| 接口文档     | springdoc-openapi-starter-webmvc-ui（Swagger UI）               | 2.5.0         |
| 参数校验     | spring-boot-starter-validation (Jakarta Bean Validation)      | 随 Boot        |
| AOP      | spring-boot-starter-aop                                       | 随 Boot        |
| 构建       | Maven                                                         | 3.9.9         |
| 前端       | Vue 3 + vue-router 4                                          | 3.5.x / 4.x   |
| 前端构建     | Vite + @vitejs/plugin-vue                                     | 5.4.x / 5.x   |
| 版本管理     | **GitHub**（任务书必选项）；本地 Git 管理全部代码                              | —             |
| 缓存 Redis | 未使用（任务书为可选项）；Token 黑名单改用 `token_blacklist` 表持久化，效果等价且免装 Redis | —             |

> 任务书要求「必须使用 GitHub 或 GitLab，仓库需对教师/助教开放访问权限」，且「期末以现场演示和**代码仓库（含 README）**两部分评分」。平台已确定为 **GitHub**，仓库创建、权限开放、remote 关联与推送的完整操作见 [docs/repository.md](docs/repository.md)；当前进度如实列于第 7 节与第 13 节。

---

## 4. 系统架构

### 4.1 总体架构图

```mermaid
flowchart LR
    B["浏览器<br/>Vue 3 + Vite"] -->|"HTTP / JSON<br/>Bearer Token"| F["前端 Dev Server<br/>:5173 (proxy /api)"]
    F -->|"/api/**"| S["Spring Boot 3 后端<br/>:8080"]
    subgraph S["后端 Spring Boot 3（无状态）"]
        C["Controller 接口层<br/>@Valid / @RequirePermission"]
        A["PermissionAspect AOP<br/>后端强制权限校验"]
        SV["Service 业务层<br/>事务 / 状态机 / 数据归属"]
        M["Mapper 数据层<br/>MyBatis-Plus"]
        SEC["JwtAuthenticationFilter<br/>解析 Token → 查黑名单 → 实时联查权限"]
    end
    S --> SEC --> A --> C --> SV --> M
    M --> DB[("MySQL 8<br/>iiot_workorder<br/>10 张表")]
    S -.->|"Swagger UI<br/>/api/swagger-ui.html"| B
    style DB fill:#eaf2ff,stroke:#1f6feb
```

> 外部服务：无。Redis 为可选项，本项目未引入；JWT 黑名单落在 MySQL 表中，属于持久化数据库实现，非内存 Map。

### 4.2 后端分层图（一次请求的层级流转）

```mermaid
flowchart TB
    R["HTTP 请求"] --> F["JwtAuthenticationFilter（Security 过滤器链）"]
    F -->|"401 凭证失效/黑名单命中"| E["RestAuthEntryPoint → {code:401,...}"]
    F --> D["DispatcherServlet → Controller"]
    D --> V["@Valid 参数校验 → 400 统一格式"]
    V --> A["PermissionAspect 读 @RequirePermission"]
    A -->|"缺权限"| P["BusinessException(403) → 全局异常处理"]
    A --> S["Service（@Transactional）"]
    S --> M["Mapper / MyBatis-Plus"]
    M --> DB[("MySQL")]
    S --> VO["Entity → VO 转换（丢弃 password）"]
    VO --> OUT["R{code,message,data}"]
```

### 4.3 一次请求从登录 → 携带 Token → 权限校验的完整时序图

```mermaid
sequenceDiagram
    autonumber
    participant U as 用户/浏览器
    participant C as AuthController
    participant S as AuthService
    participant DB as MySQL
    participant F as JwtAuthenticationFilter
    participant A as PermissionAspect
    participant Biz as 业务 Service

    U->>C: POST /api/auth/login {username,password}
    C->>S: login()
    S->>DB: 按 username 查用户 + BCrypt.matches 校验
    S-->>U: 统一失败提示「用户名或密码错误」或 JWT(jti,uid,exp)
    Note over U: 前端存 token，后续请求带 Authorization: Bearer <token>

    U->>F: GET /api/work-orders + Bearer Token
    F->>F: 验签 + 过期校验
    F->>DB: 查 token_blacklist(jti)：命中则 401
    F->>DB: 5 表联查 sys_user_role/role_permission 得权限编码（实时）
    F->>F: 写入 SecurityContext(LoginUser + authorities)
    F->>A: 进入 @RequirePermission("workorder:list")
    A->>A: 权限集合是否包含该编码？否则抛 403
    A->>Biz: 执行业务（含数据归属校验 + 状态机）
    Biz->>DB: 分页查询 / 更新
    Biz-->>U: R{code:200,message,data}

    U->>C: POST /api/auth/logout
    C->>DB: 把 jti 写入 token_blacklist
    U->>F: 用旧 Token 再调接口
    F-->>U: 401（服务端凭证已失效）
```

**权限校验在代码中的实现位置（对应评分项）**

| 环节                                  | 文件                                                                        |
| ----------------------------------- | ------------------------------------------------------------------------- |
| Token 生成/解析、jti、过期                  | `security/JwtTokenProvider.java`                                          |
| 黑名单校验 + 实时联查权限 + 写入 SecurityContext | `security/JwtAuthenticationFilter.java`                                   |
| 401 / 403 统一 JSON                   | `security/RestAuthEntryPoint.java`、`RestAccessDeniedHandler.java`         |
| 自定义权限注解                             | `annotation/RequirePermission.java`                                       |
| **AOP 后端强制校验（绕过前端直接调接口也返回 403）**    | `aspect/PermissionAspect.java`                                            |
| 退出登录使凭证失效                           | `service/impl/AuthServiceImpl.java#logout` + `entity/TokenBlacklist.java` |
| 数据归属校验（防水平越权）                       | `service/impl/WorkOrderServiceImpl.java#assertOwner`                      |
| 统一返回 / 全局异常（不返回堆栈）                  | `common/R.java`、`common/GlobalExceptionHandler.java`                      |

---

## 5. RBAC 设计

### 5.1 数据模型（5 张表）

`sys_user` ⟷ `sys_user_role` ⟷ `sys_role` ⟷ `sys_role_permission` ⟷ `sys_permission`（两个多对多，支持一个用户多个角色）。权限粒度到 **接口/操作** 级别（`module:action`），共 28 条。

### 5.2 角色列表

| 角色编码                  | 角色名   | 说明                                   | 种子演示账号                   |
| --------------------- | ----- | ------------------------------------ | ------------------------ |
| `SUPER_ADMIN`         | 超级管理员 | 全部 28 项权限，用户/角色/权限管理                 | `admin`                  |
| `MAINTENANCE_MANAGER` | 维修主管  | 审批、驳回、派单、完工、设备/车间台账、查看全部工单           | `manager`（`tech01` 兼此角色） |
| `OPERATOR`            | 车间操作工 | **最低权限角色**，注册新用户默认分配；只读台账 + 自己工单增删改查 | `operator`、`tech01`      |

### 5.3 「角色 × 权限」矩阵（✓ = 拥有）

| 权限编码                      |                  对应接口/操作                  | SUPER_ADMIN | MAINTENANCE_MANAGER | OPERATOR |
| ------------------------- | :---------------------------------------: | :---------: | :-----------------: | :------: |
| `system:user:list`        |        GET /users, GET /users/{id}        |      ✓      |          ✓          |          |
| `system:user:create`      |                POST /users                |      ✓      |                     |          |
| `system:user:update`      |          PUT /users/{id}（含禁用/启用）          |      ✓      |                     |          |
| `system:user:delete`      |             DELETE /users/{id}            |      ✓      |                     |          |
| `system:user:assign-role` |           PUT /users/{id}/roles           |      ✓      |                     |          |
| `system:role:list`        |                 GET /roles                |      ✓      |                     |          |
| `system:role:create`      |                POST /roles                |      ✓      |                     |          |
| `system:role:update`      |              PUT /roles/{id}              |      ✓      |                     |          |
| `system:role:delete`      |             DELETE /roles/{id}            |      ✓      |                     |          |
| `system:role:assign-perm` |        PUT /roles/{id}/permissions        |      ✓      |                     |          |
| `system:perm:list`        |              GET /permissions             |      ✓      |                     |          |
| `device:list`             |                GET /devices               |      ✓      |          ✓          |     ✓    |
| `device:create`           |               POST /devices               |      ✓      |          ✓          |          |
| `device:update`           |             PUT /devices/{id}             |      ✓      |          ✓          |          |
| `device:delete`           |            DELETE /devices/{id}           |      ✓      |          ✓          |          |
| `workshop:list`           |        GET /workshops, /all, /{id}        |      ✓      |          ✓          |     ✓    |
| `workshop:create`         |              POST /workshops              |      ✓      |          ✓          |          |
| `workshop:update`         |            PUT /workshops/{id}            |      ✓      |          ✓          |          |
| `workshop:delete`         |           DELETE /workshops/{id}          |      ✓      |          ✓          |          |
| `workorder:list`          |    GET /work-orders, /{id}, /{id}/logs    |      ✓      |          ✓          |     ✓    |
| `workorder:list-all`      | GET /work-orders?scope=all（Service 内二次校验） |      ✓      |          ✓          |          |
| `workorder:create`        |          POST /work-orders（操作工提交）         |      ✓      |                     |     ✓    |
| `workorder:update`        |           PUT /work-orders/{id}           |      ✓      |                     |     ✓    |
| `workorder:delete`        |          DELETE /work-orders/{id}         |      ✓      |                     |     ✓    |
| `workorder:approve`  |  POST /work-orders/{id}/approve |      ✓      |          ✓          |          |
| `workorder:reject`   |  POST /work-orders/{id}/reject  |      ✓      |          ✓          |          |
| `workorder:assign`   |  POST /work-orders/{id}/assign  |      ✓      |          ✓          |          |
| `workorder:complete` | POST /work-orders/{id}/complete |      ✓      |          ✓          |          |

**权限实时生效的实现**：`UserMapper#selectPermCodesByUserId` 在 `JwtAuthenticationFilter` 中**每次请求**都重新联查 5 张 RBAC 表，权限集合不缓存、不写死在代码里。管理员调用 `PUT /api/roles/{id}/permissions` 后，该角色用户**刷新页面（或重新登录）即按新权限生效**，用 Postman 直接调接口同样立刻返回 403/200。

### 5.4 状态流转（跨角色，非法跳转后端拒绝）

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

合法规则集中在 `common/OrderStatus.java` 状态机，流转统一入口 `WorkOrderServiceImpl#transition`；如 `PENDING -> COMPLETED`、`APPROVED -> COMPLETED` 等非法跳转返回 `409` 并提示允许的目标状态。每一步写入 `work_order_log`。

---

## 6. 数据库设计

### 6.1 ER 图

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


### 6.2 每张表的用途说明（共 **10** 张，≥ 8）

| # | 表名 | 用途 | 关键约束 |
|---|---|---|---|
| 1 | `sys_user` | 用户；密码 BCrypt 加盐哈希 | `username` / `email` 唯一，主键 |
| 2 | `sys_role` | 角色（3 个内置角色） | `role_code` 唯一 |
| 3 | `sys_permission` | 接口/操作级权限（28 条） | `perm_code` 唯一 |
| 4 | `sys_user_role` | 用户-角色多对多 | `(user_id,role_id)` 唯一 + 2 外键 |
| 5 | `sys_role_permission` | 角色-权限多对多 | `(role_id,perm_id)` 唯一 + 2 外键 |
| 6 | `workshop` | 业务实体 A：车间/产线 | `workshop_code` 唯一，`created_at/updated_at` |
| 7 | `device` | 业务实体 B：设备台账 | `device_code` 唯一，`workshop_id` 外键，`created_at/updated_at` |
| 8 | `work_order` | 业务实体 C：维修工单（状态流转） | `order_no` 唯一，3 个外键，`created_at/updated_at` |
| 9 | `work_order_log` | 状态流转日志 | `order_id` 外键 + 级联删除 |
| 10 | `token_blacklist` | 退出登录的 JWT 黑名单 | `jti` 唯一 |

业务表均含 `created_at / updated_at`（由 `config/MyMetaObjectHandler.java` 自动填充）；建表脚本 `db/schema.sql` 一键建库，种子数据 `db/data.sql` 含每角色演示账号。

---

## 7. 功能清单（按角色）

| 角色 | 已实现功能 |
|---|---|
| 全部 | 注册（唯一性校验 + 密码≥6 位含字母数字）、登录（JWT 2h 过期、统一失败提示）、退出登录（服务端黑名单，旧 Token 401）、查询当前用户角色与权限 `GET /auth/me` |
| `SUPER_ADMIN` | 用户 CRUD + 禁用/启用 + 分配角色；角色 CRUD + 分配权限；权限清单；以及下列全部业务功能 |
| `MAINTENANCE_MANAGER` | 车间/设备台账完整 CRUD；查看全部工单（分页+筛选）；审批、驳回、派单、完工；查看流转日志；查询用户列表（派单选人） |
| `OPERATOR` | 车间/设备只读；提交报修；查看/修改/删除**自己的**工单；查看自己的流转日志；分页 + 条件搜索 |

**通用能力**：服务端分页（MyBatis-Plus 分页插件）+ 至少 1 个条件搜索/筛选（工单 4 个、设备 3 个、用户 2 个）；`@Valid` + Bean Validation 参数校验；统一 `{code,message,data}` 返回与全局异常处理；RESTful 风格接口；DTO/VO 分层。

**交付前待完成（如实列出）**：

0. **版本管理（任务书必选项）**：任务书要求「必须使用 GitHub 或 GitLab，仓库需对教师/助教开放访问权限」。代码已用本地 Git 管理并提交，远程仓库创建、权限开放与推送正在进行中；完成后删除本条，详见 [docs/repository.md](docs/repository.md) 与第 13 节。

**未完成 / 已知问题（如实列出）**：

1. 前端仅用于演示，未做路由守卫级别的细粒度权限控制、未做表单错误逐字段提示（后端已强制校验，不影响评分项）。
2. 未引入 Redis（任务书可选项），Token 黑名单用 MySQL 表实现，未做过期黑名单的定时清理（仅留 `expire_at` 索引，不影响功能）。
3. 工单号按「当日序号」生成，高并发下未加分布式锁，演示环境无并发写入时不冲突。
4. `work_order` 的附件上传、消息通知、数据导出未实现（任务书未要求）。
5. 未编写自动化测试类；演示验证采用 Swagger UI / Postman / `docs/demo.md` 中的 curl 脚本。

---

## 8. 接口文档

- **Swagger UI**：<http://localhost:8080/api/swagger-ui.html>（右上角 Authorize 填入登录返回的 token）
- **OpenAPI JSON**：<http://localhost:8080/api/v3/api-docs>
- **完整接口列表（38 个）**：见 [docs/api.md](docs/api.md)

统一返回格式：`{ "code": 200, "message": "操作成功", "data": ..., "timestamp": ... }`；`401` 未认证、`403` 无权限、`400` 参数错误、`404` 不存在、`409` 冲突、`500` 服务器错误。

---

## 9. 本地运行步骤（教师按此 15 分钟内可跑起来）

**环境要求**：JDK 17、Maven 3.9+（或 IntelliJ IDEA 自带 Maven）、Node.js 18+、MySQL 5.5+/8.x、Git。

### 9.1 标准步骤（已把 java / mvn / mysql / node 加入 PATH）

```bash
# 0) 克隆仓库（仓库需对教师/助教开放访问权限）
#    地址占位符：推送完成后回填真实 HTTPS 地址，见 docs/repository.md
git clone <你的 GitHub/GitLab 仓库地址>
cd iiot-workorder

# 1) 一键建库 + 种子数据（会 DROP 并重建 iiot_workorder 库，共 10 张表）
mysql -uroot -p < db/schema.sql
mysql -uroot -p < db/data.sql

# 2) 配置数据库密码（唯一需要改的地方，二选一）
#    a) 启动后端前设环境变量：export DB_PASSWORD=你的MySQL密码（推荐，密码不入库）
#    b) 或编辑 backend/src/main/resources/application.yml 的 spring.datasource.password
#    若 MySQL 端口不是 3306，同时改 datasource.url

# 3) 启动后端（首次会自动下载 Maven 依赖，约 2-3 分钟）
cd backend
mvn spring-boot:run
# 看到 Started IiotWorkOrderApplication 即成功，端口 8080，context-path=/api

# 4) 另开一个终端启动前端
cd frontend
npm install
npm run dev
# 打开 http://localhost:5173
```

### 9.2 现场演示机替代命令（Windows，JDK / Maven / MySQL 未加入 PATH）

本机实测环境：Zulu JDK 17.0.21.1（`C:\Program Files\Zulu\zulu-17`）、IntelliJ IDEA 2025.1.3 内置 Maven 3.9.9、MySQL 8.0.46（服务 `MySQL80` 已启动，root 密码 `123456`，与 `application.yml` 默认值一致）、Node.js 22。在 **Git Bash** 中于项目根目录执行：

```bash
export JAVA_HOME="C:/Program Files/Zulu/zulu-17"
export PATH="$JAVA_HOME/bin:$PATH"
MYSQL="C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe"
MVN="C:/Program Files/JetBrains/IntelliJ IDEA 2025.1.3/plugins/maven/lib/maven3/bin/mvn.cmd"

# 1) 一键建库 + 种子数据（必须用 < 重定向整体执行，不要把 SQL 粘贴进 mysql> 客户端）
"$MYSQL" -uroot -p < db/schema.sql
"$MYSQL" -uroot -p < db/data.sql

# 2) 启动后端（MySQL 密码非 123456 时，先 export DB_PASSWORD=实际密码）
cd backend
"$MVN" spring-boot:run
# 看到 Started IiotWorkOrderApplication 即成功

# 3) 另开一个终端启动前端
cd frontend
npm install && npm run dev
```

> 也可用 IDEA 图形界面：File → Open 选 `backend`，JDK 选 17，右键 `IiotWorkOrderApplication.java` → Run。
> 端口占用、密码不一致等排错对照表见「本地运行流程说明.docx」第八步。

验证：浏览器访问 <http://localhost:5173> 用演示账号登录；或访问 Swagger UI。后端所有接口前缀为 `/api`（如 `/api/auth/login`），前端 Vite 已配置 `/api` 代理到 `http://localhost:8080`。

---

## 10. 演示账号

> 密码在数据库中为 BCrypt(rounds=10) 加盐哈希（`db/data.sql`），任何接口都不返回密码字段。

| 角色 | 用户名 | 密码 | 用途 |
|---|---|---|---|
| SUPER_ADMIN 超级管理员 | `admin` | `Admin@123` | 用户/角色/权限管理，验证权限实时生效 |
| MAINTENANCE_MANAGER 维修主管 | `manager` | `Manager@123` | 审批、驳回、派单、完工 |
| OPERATOR 车间操作工 | `operator` | `Operator@123` | 提交报修、数据归属/越权演示 |
| OPERATOR（兼 MANAGER，演示多角色） | `tech01` | `Tech@123` | 演示一个用户多个角色、越权对照 |

**现场演示建议顺序**见 [docs/demo.md](docs/demo.md)（含可直接粘贴的 curl 命令：403、退出后旧 Token 401、非法状态跳转 409、改 ID 越权 403、权限即时生效）。

---

## 11. 第三方代码声明

- **未使用**任何现成全栈后台脚手架（若依 RuoYi、JeecgBoot、Pig 等）作为项目基础；权限、登录、业务代码均为自行编写。
- 通过 Maven / npm 引入的官方开源依赖：Spring Boot、Spring Security、MyBatis-Plus、MySQL Connector/J、jjwt、SpringDoc OpenAPI、Lombok、Vue 3、vue-router、Vite、`@vitejs/plugin-vue`。版本见第 3 节与 `backend/pom.xml`、`frontend/package.json`。
- 未复制任何第三方业务代码或开源项目的源码文件。
- 架构与流程图使用 Mermaid 语法编写，可在 GitHub/GitLab 渲染。

---

## 12. AI 使用说明与核心提示词

**使用的 AI 工具**：WorkBuddy（腾讯混元 Hy），用于：数据库建模与建库脚本、Spring Boot 分层骨架、JWT/Security 过滤器链、RBAC 与 AOP 权限切面、工单状态流转、Vue 3 演示页面、README/docs 文档与 Mermaid 图示。**所有生成代码均经过人工审阅、编译验证（`mvn compile` 通过、`npm run build` 通过）与依赖版本修正**。

**核心提示词原文、对应代码文件与自己做的修改**：见 [docs/prompts.md](docs/prompts.md)。

---

## 13. 版本管理与仓库访问权限

> 完整操作手册（含界面路径、PAT、排错、网络受限替代路径）：[docs/repository.md](docs/repository.md)

### 13.1 任务书要求

「版本管理 **必须使用 GitHub 或 GitLab**，仓库需对教师/助教开放访问权限」；「用 GitHub 或 GitLab 管理全部代码」；「期末以现场演示和**代码仓库（含 README）**两部分评分」。因此仅本地 Git 不算完成。

### 13.2 现状（如实列出）

| 项 | 值 |
|---|---|
| 平台 | **GitHub**（已确定，不改用 Gitee 等其它平台） |
| 仓库名 / 地址 | `iiot-workorder` / `https://github.com/<你的用户名>/iiot-workorder.git`（**待回填**） |
| 可见性 | Public（教师用自己网络即可打开，满足开放访问权限） |
| 本地分支 / 提交 | `master`，7+ 次提交，Conventional Commits |
| 当前缺口 | `git remote -v` 为空，未关联远程、未推送；第 7 节第 0 条即此项 |

### 13.3 五步操作

1. **建仓库**：<https://github.com/new>，名 `iiot-workorder`，选 Public，**Add a README / .gitignore / License 三项全不勾**（本地已有，勾了会冲突）；复制 Quick Setup 的 HTTPS 地址。
2. **开放权限**：Public 天然满足；若 Private 则 Settings → Collaborators → Add people，角色 Read，对方须接受邀请。
3. **关联并推送**（Git Bash）：
   ```bash
   git remote add origin https://github.com/<你的用户名>/iiot-workorder.git
   git remote -v
   git push -u origin master
   ```
   GitHub 默认分支为 `main`、本地为 `master`，可用 `git push -u origin master:main` 或推送后在 Settings → Branches 改默认分支。
4. **凭据**：GitHub 不接受账号密码；Git Credential Manager 弹窗登录，或用 **Fine-grained PAT**（Contents: Read and Write，Only select repositories 勾本仓库），密码栏填 token。
5. **验证**：仓库首页可见 7+ 次提交、`backend/ frontend/ db/ docs/ README.md` 齐全、Mermaid 图正常渲染、教师无痕窗口可打开；并回填第 9 节与 `docs/repository.md` 的地址占位符、更新期末报告 docx 表述、删除第 7 节第 0 条。

### 13.4 提交规范与教师验收

沿用 `feat:` / `fix:` / `docs:` Conventional Commits。教师验收清单、常见问题（fetch first / Authentication failed / 404）与网络受限时的三条正规替代路径（换网络、Watt Toolkit、`api.github.com` API 兜底）见 [docs/repository.md](docs/repository.md) 第 3–7 节。

---

## 附：目录结构

```
iiot-workorder/
├── README.md                 本文件（评分依据，13 节 + 附录）
├── .gitignore / .gitattributes   忽略规则 / 统一 LF 入库
├── 工业互联网应用系统后端技术期末报告_阮馨怡.docx   期末报告
├── 本地运行流程说明.docx          本地运行流程与排错
├── db/
│   ├── schema.sql            一键建库（10 张表）
│   └── data.sql              种子数据（28 权限 / 3 角色 / 4 演示账号 / 设备 / 工单 / 日志）
├── docs/
│   ├── api.md                完整接口列表
│   ├── architecture.md       架构与流程图（Mermaid）
│   ├── er.md                 ER 图与表结构说明
│   ├── rbac.md               RBAC 矩阵与权限校验实现位置
│   ├── prompts.md            AI 使用说明与核心提示词
│   ├── demo.md               现场演示脚本 / 得分点验证 curl
│   ├── repository.md         版本管理与仓库访问权限（任务书必选项）
│   └── 接口文档与本地运行步骤.md  完整接口清单 + 本地运行步骤 / 排错
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── resources/application.yml
│       └── java/com/wzut/iiot/...  （分层见第 2 节）
└── frontend/
    ├── package.json / vite.config.js / index.html
    └── src/  （api / router / store / views / styles.css）
```
