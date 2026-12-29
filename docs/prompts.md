# AI 使用说明与核心提示词（对应 README 第 12 节）

**使用的 AI 工具**：WorkBuddy（腾讯混元 Hy），用于：数据库建模与建库脚本、Spring Boot 分层骨架、JWT/Security 过滤器链、RBAC 与 AOP 权限切面、工单状态流转、Vue 3 演示页面、README/docs 文档与 Mermaid 图示。所有生成代码均经过人工审阅与编译/构建验证（`mvn compile`、`npm run build`）。

## 核心提示词原文、对应代码文件与自己做的修改

| # | 生成模块 / 对应代码文件 | 核心提示词原文 | 自己做的修改 |
|---|---|---|---|
| 1 | `db/schema.sql` | 「按任务书要求设计 10 张表的建库脚本：RBAC 5 张（用户、角色、权限、用户-角色、角色-权限），业务表车间/设备/工单/流转日志，加 token_blacklist；要有主键、外键、唯一约束，业务表含 created_at/updated_at」 | 补齐与 `data.sql` 完全一致的列顺序与 28 条权限 id；外键统一命名并加 `ON DELETE CASCADE`；`sys_role_permission` 增加自增 id 以兼容批量插入 |
| 2 | `backend/pom.xml`、`IiotWorkOrderApplication.java` | 「用 Spring Boot 3.2.5 + JDK 17 建 Maven 工程，依赖 Spring Web/Security/Validation/AOP、MyBatis-Plus 3.5.7、mysql-connector-j、jjwt 0.12.5、springdoc 2.5.0、Lombok」 | 锁定 MyBatis-Plus 的 `mybatis-plus-spring-boot3-starter` 以适配 Boot 3；jjwt 改为 api/impl/jackson 三件套；去掉未使用的 Redis 依赖 |
| 3 | `security/JwtTokenProvider.java`、`JwtAuthenticationFilter.java` | 「实现 JWT 登录：Token 带 jti 与 uid、2 小时过期；过滤器验签后查 token_blacklist 黑名单，再实时联查 5 张 RBAC 表得到权限编码写入 SecurityContext」 | jjwt 0.12.x API 改为 `signWith(key)` / `verifyWith(key)`；黑名单改查 MySQL 表而非 Redis；账号被禁用时也返回 401 |
| 4 | `annotation/RequirePermission.java`、`aspect/PermissionAspect.java` | 「自定义 @RequirePermission 注解 + AOP 切面，在每个 Controller 方法前校验权限编码，缺失抛 403，绕过前端用 curl 直接调接口同样生效」 | 权限集合从 SecurityContext 的 authorities 取（来源为数据库实时联查），不在切面里缓存；403 交给全局异常处理统一输出 `{code,message,data}` |
| 5 | `service/impl/AuthServiceImpl.java` | 「实现注册（用户名唯一、密码≥6 位含字母数字、默认最低权限角色 OPERATOR）、登录（BCrypt 校验、失败统一提示）、退出（jti 写黑名单，旧 Token 401）、/auth/me 返回角色与权限」 | 密码规则同时用 `@Pattern` 注解与 Service 二次校验；注册唯一性区分 409；登录失败固定「用户名或密码错误」不泄露账号是否存在 |
| 6 | `common/OrderStatus.java`、`service/impl/WorkOrderServiceImpl.java` | 「实现跨角色状态流转：PENDING→APPROVED/REJECTED→IN_PROGRESS→COMPLETED，非法跳转后端拒绝返回 409，每步写 work_order_log；普通用户只能改自己的数据」 | 状态机改为枚举集中管理并给出中文名与允许目标状态列表；补 `scope=all` 的二次权限校验与 `assertOwner` 水平越权防护 |
| 7 | `common/R.java`、`GlobalExceptionHandler.java` | 「统一返回格式 {code,message,data,timestamp} 与全局异常处理，@Valid 校验失败返回 400 并列出字段错误，不得把 Java 异常堆栈返回前端」 | 让 HTTP 状态码与业务 code 一致（400/401/403/404/409/500）；`MethodArgumentNotValidException` 汇总为「参数校验失败 -> 字段: 说明」 |
| 8 | `frontend/src/` | 「用 Vue 3 + Vite 做一个简洁的演示前端：登录页、工单/设备/用户列表，能带 Token 调后端接口完成演示」 | 加 `/api` 代理到 8080；按 README 演示账号补快捷登录；表格只做展示与少量操作，权限仍以后端为准 |
| 9 | `README.md`、`docs/*.md` | 「按任务书 README 12 章节写文档，含 Mermaid 架构图、时序图、ER 图、RBAC 矩阵、本地运行步骤、演示账号、AI 核心提示词」 | 补齐 4 个 docs 子文件并在 README 链接；版本号与实际 pom/package.json 对齐；如实列出未完成项 |

> 说明：以上提示词为本人在开发过程中实际使用的核心指令的整理稿；AI 输出均经过人工审阅、改错与本地编译/运行验证，未直接复制任何开源项目的业务代码。
