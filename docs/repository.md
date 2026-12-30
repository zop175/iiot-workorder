# 版本管理与仓库访问权限（任务书必选项）

> 对应任务书「二、考核内容与要求（一）技术栈要求」及 README 第 13 节。

## 1. 任务书原文

> **版本管理：必须使用 GitHub 或 GitLab**，仓库需对教师/助教开放访问权限。
> 禁止直接使用现成的全栈后台脚手架……使用第三方代码必须在 README 中注明。允许使用 AI 工具，但必须在 README 中给出核心提示词。
> 期末以**现场演示和代码仓库（含 README）**两部分评分，满分 100 分。

因此「本地 Git 仓库」不等于完成：必须有远程仓库、代码已推送、教师/助教能打开。

## 2. 平台与仓库现状

| 项 | 值 |
|---|---|
| 平台 | **GitHub**（已确定，不再考虑 GitLab 分支；不要改用 Gitee 等其它平台，任务书明确限定） |
| 账号 | `zop175`（2026-12-30 注册，已验证邮箱；本地 `git config user.email` 署名仍为 `ruanxinyi@users.noreply.github.com`，不影响推送与评分） |
| 仓库名 | `iiot-workorder` |
| 仓库地址 | `https://github.com/zop175/iiot-workorder.git` |
| 可见性 | **Public**（教师用自己网络即可打开，零额外操作，正好满足"对教师/助教开放访问权限"） |
| 本地分支 / 远端默认分支 | `master` / `main`（以 `master:main` 推送） |
| 提交 | 5 次，Conventional Commits |
| 当前状态 | **已完成**：空仓库已创建、Public 已开放、`origin` 已关联、全部提交已推送（2026-12-30） |

## 3. 五步操作

### 第 1 步：创建空仓库（本人登录网页操作）

打开 <https://github.com/new>（或右上角 `+` → New repository）：

| 表单项 | 取值 |
|---|---|
| Owner / Repository name | 自己账号 / `iiot-workorder` |
| Description | 可选：工业设备运维工单管理系统（课程设计） |
| 可见性 | **Public** |
| **Add a README / Add .gitignore / Choose a license** | **三项全不勾** ⚠️ 本地已有，勾了会产生合并冲突 |
| Hash algorithm | 默认 SHA-1 |

点 **Create repository**，复制 Quick Setup 页的 HTTPS 地址：
`https://github.com/zop175/iiot-workorder.git`

> 本次实际操作：因 `github.com` 网页域名偶发超时，改用第 7 节方案 3 的官方 API 兜底（`POST /user/repos`，短期 Classic PAT + `repo` scope）创建空仓库，效果与网页创建完全一致。

### 第 2 步：对教师/助教开放访问权限

- Public：天然满足，无需额外操作。
- 若用 Private：仓库 → **Settings → 侧栏 Access → Collaborators → Add people**，输入教师 GitHub 用户名，角色 **Read**，**对方须在邮件里接受邀请**。验证：无痕窗口打开仓库链接能看到 README 与提交历史。

### 第 3 步：关联远程并推送（Git Bash）

```bash
cd "<项目根目录>"
git remote add origin https://github.com/zop175/iiot-workorder.git
git remote -v                 # 应出现 fetch / push 两行
git push -u origin master:main
```

> GitHub 网页默认分支为 `main`，本地为 `master`。为避免网页首页显示空的 `main`，可用
> `git push -u origin master:main`（把本地历史推到默认分支），或在推送后于
> **Settings → Branches** 把默认分支改为 `master`。

### 第 4 步：推送凭据（GitHub 不接受账号密码）

- **最省事**：Windows 版 Git 自带 Git Credential Manager，`git push` 会弹 GitHub 登录窗口，浏览器授权即可。
- 没弹窗则造 **Fine-grained PAT**：头像 → **Settings → Developer settings → Personal access tokens → Fine-grained tokens → Generate new token**；
  `Resource owner` 选自己、`Repository access` 选 **Only select repositories** 勾 `iiot-workorder`、Permissions → **Contents: Read and Write**；生成后立刻复制（只显示一次）。推送时 `Username` 填 GitHub 用户名，`Password` 填**这个 token**。
- 备选 Classic PAT：同入口 → **Tokens (classic)** → Generate new token (classic) → 勾 `repo` scope。
- 安全：设短期有效期（7~90 天）、最小权限，用完在 Settings 删除，不要贴到公开场合。

### 第 5 步：验证（教师验收清单）

- [x] 仓库首页能看到 5 次提交，`backend/ frontend/ db/ docs/ README.md` 齐全
- [ ] README 能正常渲染，Mermaid 架构图 / 时序图 / ER 图可见
- [ ] 第 10 节 4 个演示账号、第 9 节本地运行步骤、第 12 节 AI 提示词齐全
- [ ] 教师/助教用自己的网络（无痕窗口）能打开仓库，不是 404
- [ ] `docs/repository.md`、README 第 9 节、`docs/接口文档与本地运行步骤.md` 中的地址占位符已回填真实 URL
- [x] 期末报告 docx 中「本地 Git 仓库 / 两次提交」表述已改为远程仓库口径
- [x] README 第 7 节「交付前待完成」第 0 条已删除

## 4. 提交规范

沿用 Conventional Commits：`feat:` 新功能、`fix:` 修复、`docs:` 文档。示例：

```bash
git add README.md docs/repository.md
git commit -m "docs: 补全版本管理与仓库访问权限说明"
git push
```

## 5. 回填与收尾（均已完成，2026-12-30）

| 位置 | 实际内容 |
|---|---|
| `README.md` 第 9 节 | `git clone https://github.com/zop175/iiot-workorder.git` |
| `docs/接口文档与本地运行步骤.md` | 同上真实 HTTPS 地址 |
| 本文档第 2 节、第 3 步 | 账号 `zop175`、地址已回填 |
| `README.md` 第 13 节 | 现状表与操作记录已更新为"已完成" |
| 期末报告 docx | 「代码托管于 GitHub 远程仓库 `https://github.com/zop175/iiot-workorder`（Public，已向教师/助教开放访问权限），并保留 5 次提交记录」 |
| `README.md` 第 7 节 | 「交付前待完成」第 0 条已删除 |

## 6. 常见问题

| 现象 | 处理 |
|---|---|
| `rejected (fetch first)` | 建仓库时误勾了 README，先 `git pull --rebase origin master` 再 push |
| `Authentication failed` | 密码栏要填 PAT（不是账号密码），Username 仍填 GitHub 用户名 |
| `fatal: remote origin already exists` | 用 `git remote set-url origin <新地址>` |
| 教师打开 404 | 仓库为 Private 且未邀请，改 Public 或按第 2 步邀请 |
| `Port 8080 was already in use` 等运行问题 | 见 `docs/接口文档与本地运行步骤.md` 2.6 节与「本地运行流程说明.docx」第八步 |

## 7. 网络受限时的替代路径

曾在一台电脑上实测：`github.com/` 与 `/new` 连续 5 次 10 秒超时（HTTP 000），但 `api.github.com` HTTP 200、`codeload.github.com` 301；TCP 443 能握手但带 `github.com` 的 TLS 握手超时，绕过代理直连、改 hosts 均无效 —— **属于对该域名的 TLS 层干扰，不是 DNS 或链接错误，改 DNS / hosts 无效**。

按优先级的三个正规方案（**不需要 VPN / 代理出境工具，不要装来路不明的加速器**）：

1. **换正常网络**（推荐手机热点）：最省事，自测 `curl -s -m 10 -o /dev/null -w "%{http_code}\n" https://github.com/new`，返回非 `000` 即可继续；
2. **Watt Toolkit**（正规开源工具，本地网络加速）：仅做本机网络加速；
3. **`api.github.com` 官方 API 兜底**：该域名可达时，可用 GitHub REST API 创建仓库（`POST /user/repos`，需 PAT），再用 `git push` 推送。

换机后复测：`api.github.com` 200、`codeload.github.com` 301，但 `github.com` 网页域名仍偶发 `ERR_CONNECTION_TIMED_OUT`。最终采用上面的方案 3（`api.github.com` API 建仓库）与方案 1（换网络完成网页侧邮箱验证与 PAT 生成）组合，于 2026-12-30 完成建仓库、推送与全部文档回填。
