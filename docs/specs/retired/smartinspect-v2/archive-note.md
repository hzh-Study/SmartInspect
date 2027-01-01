# smartinspect-v2 · 历史工作流收尾记录

- 处理日期：2027-01-01
- 处理类型：保留需求与任务记录，关闭无法恢复的 Helix Apply 工作流；不是 Helix Archive 完成凭证。
- 实现基线：V2 实现合并提交 `586ff94f82b40f233d17a810b954ab0a539862b9`，该提交仍在当前 `master` 历史中。
- 任务记录：原 `spec.md` 与 `tasks.md` 原样保留；Tasks 最后记录为 10/10 completed，Spec 最后状态为 applying。
- 阻断原因：当前 checkout 缺少 `.helixharness/workflow/smartinspect-v2/apply-state.json`，Apply 门禁返回 `Apply state is missing or unsafe`。原始工作区基线无法从当前受支持的流程恢复，故没有生成 V2 `verify-report.md`，也没有伪造双轴 Review 或正式完成归档。
- 阶段记录：本次恢复尝试在 Helix 账本中以 `blocked` / `apply_state_missing` 收口。

## 当前自动化验证

以下验证针对当前 `master` 工作区执行并通过：

| 范围 | 命令 | 结果 |
|---|---|---|
| 后端 | `mvn -q '-Dspring.flyway.validate-on-migrate=false' test`（`backend`） | 96 项通过 |
| 管理端 | `npm run build`（`admin-web`） | 通过 |
| 管理端浏览器 | `npx playwright test`（`admin-web`） | 8/8 通过 |
| 小程序 | `npm test`（`mini-program`） | 3 个测试文件、7 项通过 |
| 小程序构建 | `npm run build:mp-weixin`（`mini-program`） | 通过 |
| Harness | `python docs/harness/linters/invariant-check.py` | 通过；当前无自动化不变量规则 |
| Harness | `python docs/harness/linters/spec-sync-check.py` | 通过 |
| 差异格式 | `git diff --check` | 通过 |

这些结果证明本轮代码自动化检查通过，不替代 V2 专属的 Apply 证据与 Standards/Spec 双轴评审。真实微信平台和真机、真实模型服务、外部集成平台、Docker 交付及其他需要外部环境的验收仍按原需求中的限制处理。

## 重开方式

需要继续这项产品能力时，使用新的 Helix Propose 请求建立可追踪需求，并引用本目录中的原 spec/tasks 作为历史背景。不要把本目录移动回 `active`，也不要把本记录当作 V2 已通过正式 Archive。
