# 系统架构与流程图（对应 README 第 4 节）

## 4.1 总体架构图

```mermaid
flowchart LR
    B["浏览器<br/>Vue 3 + Vite"] -->|"HTTP / JSON<br/>Bearer Token"| F["前端 Dev Server<br/>:5173 (proxy /api)"]
    F -->|"/api/**"| S["Spring Boot 3 后端 :8080"]
    subgraph S["后端（无状态）"]
        SEC["JwtAuthenticationFilter<br/>验签 / 黑名单 / 实时联查权限"]
        C["Controller<br/>@Valid / @RequirePermission"]
        A["PermissionAspect AOP<br/>后端强制权限校验"]
        SV["Service<br/>事务 / 状态机 / 数据归属"]
        M["Mapper (MyBatis-Plus)"]
    end
    S --> SEC --> A --> C --> SV --> M
    M --> DB[("MySQL 8<br/>iiot_workorder<br/>10 张表")]
    S -.->|"Swagger UI"| B
```

外部服务：无。Redis 为可选项，本项目用 `token_blacklist` 表实现 JWT 黑名单，属于持久化数据库实现。

## 4.2 后端分层图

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

包结构：`controller / service(+impl) / mapper / entity / dto / vo / security / annotation / aspect / config / common / util`，严格 MVC 分层，Controller 只做参数接收与返回，DTO 入参、VO 出参，实体绝不直接返回前端。

## 4.3 登录 → 携带 Token → 权限校验时序图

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

## 4.4 关键实现位置

| 环节 | 文件 |
|---|---|
| Token 生成/解析、jti、过期 | `security/JwtTokenProvider.java` |
| 黑名单校验 + 实时联查权限 + SecurityContext | `security/JwtAuthenticationFilter.java` |
| 401 / 403 统一 JSON | `security/RestAuthEntryPoint.java`、`RestAccessDeniedHandler.java` |
| 自定义权限注解 | `annotation/RequirePermission.java` |
| AOP 后端强制校验（绕过前端也 403） | `aspect/PermissionAspect.java` |
| 退出登录使凭证失效 | `service/impl/AuthServiceImpl.java#logout` + `entity/TokenBlacklist.java` |
| 数据归属校验 | `service/impl/WorkOrderServiceImpl.java#assertOwner` |
| 统一返回 / 全局异常 | `common/R.java`、`common/GlobalExceptionHandler.java` |
