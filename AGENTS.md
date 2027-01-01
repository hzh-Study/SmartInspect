# HelixHarness 导航

## 项目概述

智巡云 SmartInspect 是园区设备巡检与维修的个人简历项目，已有稳定业务代码，后端为 Java 21 / Spring Boot 4.2.1 模块化单体，使用 PostgreSQL；客户端包括 uni-app 微信小程序和 Vue 3 管理端。详见 [产品需求](SmartInspect-PRD.md)。

## 目录导航

- [项目约束](docs/harness/index.md) 收录已确认的规则和检查入口。
- [知识库](docs/knowledge/index.md) 说明项目目标、扫描技术基线及运行和测试计划。
- [业务不变量](docs/harness/invariants/biz.md) 记录已确认业务约束及来源。
- [架构约束](docs/harness/architecture/index.md) 记录模块化单体、数据源和通信现状。
- `docs/specs/active/<feature>/` 存放当前需求。Propose 生成 `spec.md` 与 `tasks.md`，Apply 生成 `verify-report.md`。
- `docs/specs/completed/<feature>/` 存放通过 Archive 门禁的三份工件。
- `docs/specs/retired/<feature>/` 保存停止或待重开的历史工作流；这不代表通过 Helix Archive，也不代表功能交付证据齐全。
- [检查与评审](docs/hooks/index.md) 说明写后检查、工作流门禁和代码评审清单。

## 关键约束速览

以下规则由项目发起人确认，详见 [项目约束](docs/harness/index.md)。

- 由巡检员决定是否报修，记录异常不会自动报修。
- 预加载任务后支持离线巡检。
- 恢复联网后支持重试，同一次提交重复送达时应去重。
- 后端使用 Java。

<!-- helix:commands:start -->
## 常用命令

按当前宿主选择入口；同一项目可由多个宿主使用，保留两组指引。

| 命令 | Cursor / Antigravity | Claude Code / Codex / Pi Coding Agent |
| --- | --- | --- |
| 初始化 | `/helix-init` | `/helix:init` |
| 需求规划 | `/helix-propose` | `/helix:propose` |
| 执行实现 | `/helix-apply` | `/helix:apply` |
| 归档 | `/helix-archive` | `/helix:archive` |
| 单元测试 | `/helix-ut` | `/helix:ut` |
| 修复未归档需求 | `/helix-bug-fix` | `/helix:bug-fix` |
| 更新插件 | `/helix-update` | `/helix:update` |
| 查看状态 | `/helix-status` | `/helix:status` |
| 用户配置 | `/helix-config` | `/helix:config` |

Cursor / Antigravity 使用 `/helix-propose <feature> <requirement-or-path> --loop`；Claude Code / Codex / Pi Coding Agent 使用
`/helix:propose <feature> <requirement-or-path> --loop`，按顺序执行 Propose → Apply → Archive。
仅入口写法不同；参数、路径、引号与命令适用范围保持一致。`bug-fix` 仅用于未归档的单仓需求。
<!-- helix:commands:end -->

## Agent 工作规则

- 默认在当前项目目录内开发，切换分支时优先复用当前工作区。确需独立 Git 工作区（worktree）时，只能放在主仓库根目录下的 `.worktrees/<分支简称>/`，并确认该目录已被 Git 忽略。禁止在项目的父目录创建并列工作区或仓库副本。
- 用户已启动的命令应持续执行至完成或遇到真实阻断；协议加载和预检只是中间步骤，不能以尚未加载完毕为由主动结束。遇到阻断时说明具体原因、已完成步骤和所需操作；无需用户重新发送已授权的命令。
- 先读 `docs/harness/index.md` 和 `docs/knowledge/index.md`，按“加载时机”选择与任务相关的文件。Propose 和 Apply 必读 [项目上下文](docs/knowledge/project-context.md)。
- 保留用户已有内容。以当前需求及已确认约束为准，区分拟定方案与已验证的实现。完整命令以插件 `commands/` 为准。
- 实现、验证和归档均须有实际工件证据。Apply 执行 Standards 和 Spec 双轴评审。
- 归档前展示知识修改建议，按用户确认的范围更新。提交和推送遵循当前命令的授权规则。

- Git 提交身份未配置时，自行使用仓库本地身份 SmartInspect Developer <smartinspect-dev@users.noreply.github.com>，无需询问用户；已有身份保持不变。



