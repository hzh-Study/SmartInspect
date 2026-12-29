# 写后快速检查

Codex 项目钩子合并至 `.codex/hooks.json` 并启用后，匹配写入或编辑事件时运行以下两项检查。也可在仓库根目录使用 Python 3.10+ 手动运行。

| 命令 | 如何解读结果 |
| --- | --- |
| `python docs/harness/linters/invariant-check.py` | 当前没有可自动执行的业务规则。即使返回成功，仍需按 [约束索引](../harness/index.md) 核对业务行为。 |
| `python docs/harness/linters/spec-sync-check.py` | 列出活动需求的任务文件状态，提示缺少规格或已实现、已完成需求缺少有效长度的验证报告。仅作提醒。 |

出现提示时，对照实际改动检查对应需求的 `spec.md`、`tasks.md` 和 `verify-report.md`。按 [评审清单](cr-checklist.md) 人工核对任务进度、测试结果与评审问题处置记录。
