# 检查与评审

| 文件/目录 | 定位 | 加载时机 |
| --- | --- | --- |
| [post-action.md](post-action.md) | 运行时钩子（runtime hooks）与写后检查 | 修改文件后排查检查结果时 |
| [cr-checklist.md](cr-checklist.md) | 代码评审清单（review checklists） | 评审实现、复核问题处置时 |

工作流门禁（workflow gates）由 Apply 和 Archive 执行。Apply 在活动需求的 `verify-report.md` 中记录测试与评审证据，Archive 在归档前核对工件和结论。写后脚本只提供快速反馈，无法代替工作流验收。
