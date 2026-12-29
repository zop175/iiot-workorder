# 现场演示脚本 / 得分点验证

> 所有命令在 Git Bash / Linux / macOS 终端执行；Windows PowerShell 请把 `curl` 换成 `curl.exe` 并调整引号。
> 后端地址 `http://localhost:8080/api`，Swagger UI <http://localhost:8080/api/swagger-ui.html>。
> 前端页面同样可完成以下演示（更直观），本文件用 curl 是为了印证「绕过前端直接调接口」也生效。

```bash
BASE=http://localhost:8080/api
```

---

## 一、认证与登录（10 分）

### 1.1 注册：密码规则由后端校验（400）

```bash
# 弱密码（纯数字）→ 400 参数校验失败
curl -X POST $BASE/auth/register -H "Content-Type: application/json" \
  -d '{"username":"weakuser","password":"123456"}'
# 预期: {"code":400,"message":"参数校验失败 -> password: 密码长度至少 6 位，且必须同时包含字母和数字",...}
```

### 1.2 注册：唯一性校验 + 默认最低权限角色

```bash
curl -X POST $BASE/auth/register -H "Content-Type: application/json" \
  -d '{"username":"newop","password":"Abc12345","realName":"新操作工"}'
# 再注册一次 → 409 用户名已存在
# 用 newop/Abc12345 登录后调 /auth/me → roles=["OPERATOR"]（最低权限）
```

### 1.3 登录失败统一提示（不泄露用户是否存在）

```bash
curl -X POST $BASE/auth/login -H "Content-Type: application/json" -d '{"username":"nobody","password":"xxxxxx"}'
curl -X POST $BASE/auth/login -H "Content-Type: application/json" -d '{"username":"admin","password":"wrongpwd"}'
# 两次均返回 401「用户名或密码错误」，提示完全一致
```

### 1.4 登录 + 退出后旧 Token 返回 401（关键得分点）

```bash
OP_TOKEN=$(curl -s -X POST $BASE/auth/login -H "Content-Type: application/json" \
  -d '{"username":"operator","password":"Operator@123"}' | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])")

# 退出前可用
curl -s $BASE/work-orders -H "Authorization: Bearer $OP_TOKEN" | head -c 200

# 退出登录
curl -s -X POST $BASE/auth/logout -H "Authorization: Bearer $OP_TOKEN"

# 用旧 Token 再调 → 401
curl -i $BASE/work-orders -H "Authorization: Bearer $OP_TOKEN" | head -15
# 预期: HTTP/1.1 401 + {"code":401,"message":"凭证无效或已失效，请重新登录"}
```

### 1.5 密码不明文、任何接口不返回 password

```bash
curl -s $BASE/users -H "Authorization: Bearer $ADMIN_TOKEN"
# 返回的 UserVO 字段中无 password；数据库中为 $2a$10$... BCrypt 哈希
```

---

## 二、RBAC 权限管理（20 分）

```bash
ADMIN_TOKEN=$(curl -s -X POST $BASE/auth/login -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123"}' | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])")
MG_TOKEN=$(curl -s -X POST $BASE/auth/login -H "Content-Type: application/json" \
  -d '{"username":"manager","password":"Manager@123"}' | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])")
OP_TOKEN=$(curl -s -X POST $BASE/auth/login -H "Content-Type: application/json" \
  -d '{"username":"operator","password":"Operator@123"}' | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])")
```

### 2.1 绕过前端直接调用，无权限返回 403

```bash
curl -i $BASE/users -H "Authorization: Bearer $OP_TOKEN" | head -12
# 预期 403: {"code":403,"message":"无权限执行该操作，缺少权限: system:user:list"}

curl -i -X POST $BASE/work-orders/1/approve -H "Content-Type: application/json" \
  -H "Authorization: Bearer $OP_TOKEN" -d '{}' | head -12
# 预期 403: 缺少权限 workorder:approve（操作工不能审批自己的单）
```

### 2.2 当前用户权限接口（供前端使用）

```bash
curl -s $BASE/auth/me -H "Authorization: Bearer $OP_TOKEN"
# {"code":200,"data":{"userId":3,"username":"operator","roles":["OPERATOR"],
#  "permissions":["device:list","workshop:list","workorder:list","workorder:create","workorder:update","workorder:delete"]}}
```

### 2.3 数据归属校验（防水平越权，改请求 ID 无效）

```bash
# 工单 2 属于 tech01，operator 尝试修改 → 403
curl -i -X PUT $BASE/work-orders/2 -H "Content-Type: application/json" \
  -H "Authorization: Bearer $OP_TOKEN" -d '{"title":"越权尝试"}' | head -12
# 预期 403: 只能操作自己的数据，无权访问他人工单

# 普通用户带 scope=all 想看全部 → 403
curl -i "$BASE/work-orders?scope=all" -H "Authorization: Bearer $OP_TOKEN" | head -12
```

### 2.4 权限可配置、即时生效（不写死在代码里）

```bash
# 1) 先给 OPERATOR 角色(id=3)追加 system:user:list 权限(id=1)
curl -s $BASE/roles -H "Authorization: Bearer $ADMIN_TOKEN"     # 查看现有 permIds
curl -s -X PUT $BASE/roles/3/permissions -H "Content-Type: application/json" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d '{"permIds":[12,16,20,22,23,24,1]}'

# 2) 无需重启后端、无需重新登录，operator 刷新直接调用
curl -s $BASE/users -H "Authorization: Bearer $OP_TOKEN" | head -c 200   # 现在返回 200

# 3) 演示完改回，避免影响后续演示
curl -s -X PUT $BASE/roles/3/permissions -H "Content-Type: application/json" \
  -H "Authorization: Bearer $ADMIN_TOKEN" -d '{"permIds":[12,16,20,22,23,24]}'
curl -i $BASE/users -H "Authorization: Bearer $OP_TOKEN" | head -12       # 又变回 403
```

### 2.5 用户/角色管理接口（增删改查、禁用启用、分配角色/权限）

```bash
curl -s "$BASE/users?pageNum=1&pageSize=10&keyword=op&enabled=1" -H "Authorization: Bearer $ADMIN_TOKEN"
curl -s -X PUT $BASE/users/3 -H "Content-Type: application/json" -H "Authorization: Bearer $ADMIN_TOKEN" -d '{"enabled":0}'
curl -s -X PUT $BASE/users/3 -H "Content-Type: application/json" -H "Authorization: Bearer $ADMIN_TOKEN" -d '{"enabled":1}'
curl -s -X PUT $BASE/users/4/roles -H "Content-Type: application/json" -H "Authorization: Bearer $ADMIN_TOKEN" -d '{"roleIds":[3,2]}'
curl -s $BASE/roles -H "Authorization: Bearer $ADMIN_TOKEN"
curl -s $BASE/permissions -H "Authorization: Bearer $ADMIN_TOKEN"
```

---

## 三、业务功能与数据库（20 分）

### 3.1 跨角色状态流转（合法 + 非法跳转被后端拒绝）

```bash
# 操作工提交报修 → PENDING
NEW=$(curl -s -X POST $BASE/work-orders -H "Content-Type: application/json" \
  -H "Authorization: Bearer $OP_TOKEN" \
  -d '{"title":"演示：主轴异响","description":"现场演示用","deviceId":1,"faultLevel":"HIGH"}')
echo $NEW     # data.status = PENDING, data.reporterName = 李操作
ID=$(echo $NEW | python -c "import sys,json;print(json.load(sys.stdin)['data']['id'])")

# 非法跳转：未审批直接完工 → 409
curl -i -X POST $BASE/work-orders/$ID/complete -H "Content-Type: application/json" \
  -H "Authorization: Bearer $MG_TOKEN" -d '{}' | head -12
# 预期 409: 非法状态跳转: PENDING(待审批) -> COMPLETED(已完成)，允许的目标状态: [APPROVED, REJECTED]

# 合法链路：主管审批 → 派单 → 完工
curl -s -X POST $BASE/work-orders/$ID/approve -H "Content-Type: application/json" -H "Authorization: Bearer $MG_TOKEN" -d '{"remark":"同意维修"}'
curl -s -X POST $BASE/work-orders/$ID/assign   -H "Content-Type: application/json" -H "Authorization: Bearer $MG_TOKEN" -d '{"assigneeId":2,"remark":"派给王维修"}'
curl -s -X POST $BASE/work-orders/$ID/complete -H "Content-Type: application/json" -H "Authorization: Bearer $MG_TOKEN" -d '{"remark":"已更换轴承"}'

# 终态再流转 → 409
curl -i -X POST $BASE/work-orders/$ID/approve -H "Content-Type: application/json" -H "Authorization: Bearer $MG_TOKEN" -d '{}' | head -12

# 查看完整流转日志
curl -s $BASE/work-orders/$ID/logs -H "Authorization: Bearer $MG_TOKEN"
```

### 3.2 服务端分页 + 条件搜索/筛选

```bash
curl -s "$BASE/work-orders?pageNum=1&pageSize=5&keyword=WO&status=PENDING&faultLevel=HIGH" -H "Authorization: Bearer $OP_TOKEN"
curl -s "$BASE/devices?pageNum=1&pageSize=5&keyword=DEV&workshopId=1&status=FAULT" -H "Authorization: Bearer $MG_TOKEN"
curl -s "$BASE/users?pageNum=1&pageSize=5&keyword=a&enabled=1" -H "Authorization: Bearer $ADMIN_TOKEN"
# 返回 PageVO: {list, total, pageNum, pageSize}
```

### 3.3 参数校验 + 全局异常处理（不返回堆栈）

```bash
curl -i -X POST $BASE/work-orders -H "Content-Type: application/json" \
  -H "Authorization: Bearer $OP_TOKEN" -d '{"title":"","deviceId":null}' | head -12
# 预期 400: 参数校验失败 -> deviceId: 报修设备不能为空; title: 报修标题不能为空
# 任何异常响应体都是 {code,message,data}，无 Java 堆栈
```

### 3.4 一键建库验证

```bash
mysql -uroot -p < db/schema.sql
mysql -uroot -p < db/data.sql
mysql -uroot -p -e "USE iiot_workorder; SHOW TABLES;"    # 应列出 10 张表
mysql -uroot -p -e "USE iiot_workorder; SELECT id,username,LEFT(password,7) AS hash_prefix FROM sys_user;"
# hash_prefix 应为 $2a$10$
```

---

## 四、得分点核对表

| 评分项 / 硬性要求 | 验证命令 | 预期 |
|---|---|---|
| 注册唯一性 + 密码≥6 位含字母数字（后端） | 1.1 / 1.2 | 400 / 409 |
| BCrypt 加盐、不返回 password | 1.5 / 3.4 | `$2a$10$...`，VO 无字段 |
| JWT 过期、登录失败统一提示 | 1.3 | 完全一致 401 |
| 退出后旧 Token 401 | 1.4 | 401 |
| 5 表 RBAC、3 角色、接口级权限 | 3.4 / 2.2 / 2.5 | 10 张表、28 权限 |
| 后端强制校验 403（Postman/curl） | 2.1 | 403 |
| 权限即时生效、不写死代码 | 2.4 | 200 ↔ 403 |
| 数据归属 / 防水平越权 | 2.3 | 403 |
| 当前用户权限接口 | 2.2 | roles + permissions |
| ≥2 业务实体完整 CRUD、一对多 | 3.2 / Swagger | 车间/设备/工单 |
| 跨角色状态流转 + 非法跳转拒绝 | 3.1 | 409 / 正常链路 |
| 服务端分页 + 条件筛选 | 3.2 | PageVO |
| @Valid 参数校验 + 全局异常 | 3.3 | 400 统一格式 |
| 一键建库、≥8 表、每角色演示账号 | 3.4 | 10 张表 |
| README 12 章节齐全 | 人工检查 | README.md |
