# 智巡云项目约束

本索引汇总已确认的长期约束。当前代码和扫描知识用于了解现状，不能单独成为不变量；具体事实见 [知识库索引](../knowledge/index.md)。

## 全局约束摘要

1. 巡检异常由巡检员决定后续处置；记录异常不会自动触发报修。
2. 任务预加载后支持离线巡检。
3. 恢复联网后支持重试，同一次提交重复送达不得重复生成记录。
4. 后端使用 Java。

## 约束文件

| 文件/目录 | 定位 | 加载时机 |
| --- | --- | --- |
| [invariants/biz.md](invariants/biz.md) | 已确认业务不变量及其来源 | 涉及巡检、报修、离线同步或业务规则时 |
| [architecture/index.md](architecture/index.md) | 模块化单体、模块边界、通信、数据源和技术栈基线 | 涉及模块、部署、依赖或技术选型时 |
| [infrastructure/index.md](infrastructure/index.md) | 基础设施规范索引 | 涉及接口、并发、数据库、安全或日志时 |
| [infrastructure/api.md](infrastructure/api.md) | REST 接口和兼容性检查 | 涉及 API 或调用方时 |
| [infrastructure/concurrency.md](infrastructure/concurrency.md) | 并发控制现状与验证要求 | 涉及并发写、异步或调度时 |
| [infrastructure/database.md](infrastructure/database.md) | PostgreSQL、迁移与租户隔离 | 涉及数据模型或查询时 |
| [infrastructure/security.md](infrastructure/security.md) | 身份、授权、密钥和外部输入边界 | 涉及安全敏感改动时 |
| [infrastructure/logging.md](infrastructure/logging.md) | 日志与敏感信息检查 | 涉及日志或异常处理时 |
| [linters/index.md](linters/index.md) | 可执行检查入口与用途 | 修改实现或需求工件后 |
| [linters/invariant-check.py](linters/invariant-check.py) | 不变量检查脚本；当前没有自动业务规则 | 涉及已确认业务约束时 |
| [linters/spec-sync-check.py](linters/spec-sync-check.py) | 需求工件同步提醒脚本 | 更新活动需求状态或证据时 |

## 待确认

- 业务规则的自动化测试入口，以及离线提交去重标识的完整适用范围，按具体需求和知识证据确认。
- 架构文档中的版本和配置描述是扫描基线；升级或变更按需求评审，不视为冻结技术选择。
