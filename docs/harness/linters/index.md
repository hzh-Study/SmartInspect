# Linters

| 文件 | 定位 | 加载时机 |
| --- | --- | --- |
| [invariant-check.py](invariant-check.py) | 当前业务不变量自动检查入口；目前无自动规则，成功退出并提示人工核对 | 涉及巡检、报修或同步约束时 |
| [spec-sync-check.py](spec-sync-check.py) | 活动需求工件一致性提醒，warning-only | 需求状态变化、任务或验证报告更新后 |

Python 3.10+；从仓库根目录运行 `python docs/harness/linters/invariant-check.py` 和 `python docs/harness/linters/spec-sync-check.py`。脚本结果不替代人工验收或 Apply/Archive 工作流门禁。
