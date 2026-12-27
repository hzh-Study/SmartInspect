---
feature: smartinspect-mvp
spec_receipt_sha256: 963e0361eaf296633946952334faf046c6145825c4cb4dc5c197dc1df6300dd7
tasks_receipt_sha256: df6f42fdcb6b2e7dba84908ecc02ecc434eaf72f82b4334fc9ad6adea522e0f1
review_fixed_point: 4b825dc642cb6eb9a060e54bf8d69288fbee4904
review_head: 39adb2c48eae27d5c08bbda59d8f6ce76b7f0d94
review_scope_sha256: aa4b98191272c9441b55ad1a6f9fad9edf26d1ff561bd2d6e3db7662475ffccb
review_mode: parallel_subagents
standards_verdict: APPROVE
spec_verdict: APPROVE
must_fix_rounds: 4
stage_trace:
  propose: completed
  apply: completed
  archive: completed
---

# smartinspect-mvp · Evidence

Repair revision: `R-01`

R-01 的旧 Review seal 已失效；本报告仅保留最新验证与复审事实。

## AC → Task → Result

| AC | Task | Result | Evidence |
|---|---|---|---|
| AC-01 | T-01, T-03 | PASS | `CatalogManagementTest`、`FirstLoginTest`：建档、重复编号、简卡与权限 |
| AC-02 | T-04, T-05 | PASS | `PlanningTest`：发布去重、失败补跑、取消与系统延迟 |
| AC-03 | T-06, T-12 | PASS | `InspectionSubmissionTest`：设备核对、逐项提交、异常处置 |
| AC-04 | T-12 | PASS | `InspectionSubmissionTest`：报修、关联、暂不报修与同事务回滚 |
| AC-05 | T-10 | PASS | `RepairOrderTest`：派单、转派、接单与流转历史 |
| AC-06 | T-11 | PASS | `RepairOrderTest`：驳回、返工、验收与多轮记录 |
| AC-07 | T-09, T-11 | PASS | 已有工单关注/详情、关闭与设备状态聚合测试 |
| AC-08 | T-15, T-16 | PASS | `offline-store.test.ts`、`InspectionSubmissionTest`：队列隔离、照片补传、幂等回执 |
| AC-09 | T-15, T-17 | PASS | 账号隔离、任务取消/设备停用/新工单冲突测试 |
| AC-10 | T-18 | PASS | `StatsControllerTest`：12 条任务 90%/80%/20% 与明细一致 |
| AC-11 | T-14 | PASS | `CatalogManagementTest`：停用影响预览、任务取消、恢复与归档门禁 |
| AC-12 | T-10, T-11, T-13 | PASS | 并发派单、代验限制、账号交接与审计测试 |
| AC-13 | T-20, T-21, T-22 | MANUAL | Docker/k6/真机缺少目标环境；配置、脚本与阈值已交付 |
| AC-14 | T-01, T-19, T-20 | MANUAL | 本地启动与 seed/reset PASS；容器重建与卷恢复待 Docker 环境 |
| AC-15 | T-16, T-21 | MANUAL | 幂等补传实现 PASS；iOS/Android 真机联调待执行 |
| AC-16 | T-16 | PASS | 事务回滚、重复回执与照片去重测试 |
| AC-17 | T-19, T-23 | MANUAL | 演示脚本与说明已交付；两次录屏计时待演示环境 |
| AC-18 | T-01, T-02, T-13 | PASS | 首次改密、角色权限、禁用会话失效测试 |
| AC-19 | T-13 | PASS | 设备/计划/任务/维修交接及停用维修工转派测试 |
| AC-20 | T-17 | PASS | 同步新工单冲突、关联或确认另建测试 |
| AC-21 | T-05, T-18 | PASS | 系统延迟按截止时间标记、统计排除与明细测试 |
| AC-22 | T-07, T-16 | PASS | 逾期补交、离线延迟与截止后受理测试 |
| AC-23 | T-18 | PASS | 统计卡与逾期/漏检/待派单/待验签下钻 |
| AC-24 | T-15, T-17 | PASS | 预加载缓存、待同步数量、冲突保留与账号隔离测试 |
| AC-25 | T-03, T-14 | PASS | 设备检索、标签下载、停用/恢复/归档与历史查询 |
| AC-26 | T-04, T-05, T-18 | PASS | 计划预览冲突、暂停/编辑、任务筛选与补跑测试 |
| AC-27 | T-08, T-09 | PASS | 报修唯一单号、关注、补充与本人进度测试 |
| AC-28 | T-19, T-20, T-23 | MANUAL | 架构/演示/实测文档已交付；容器与录屏证据待环境 |
| AC-29 | T-24 | PASS | `mvn spring-boot:run` 启动、Flyway V25 与 `/api/auth/csrf` 返回 200 |

## TDD Evidence

| Task | AC | Test | Test File | RED | GREEN |
|---|---|---|---|---|---|
| T-13 | AC-19 | equipmentOwnerMustHandoverBeforeRoleChangeAndDisable | backend/src/test/java/com/smartinspect/auth/AccountManagementTest.java | 交接前禁用/改角色返回 409 | 交接后角色与禁用成功，审计含 HANDOVER/ROLES/DISABLE |
| T-14 | AC-11 | disableEnableAndArchiveEquipmentPreserveTasksAndOpenRepairs | backend/src/test/java/com/smartinspect/catalog/CatalogManagementTest.java | 归档存在未结束工单返回 409 | 未来任务取消、逾期保留、恢复后可排程、关单后归档 |
| T-15 | AC-24 | 按账号隔离草稿/预加载/待同步队列 | mini-program/src/offline-store.test.ts | N/A（新增纯函数测试） | 3 个用例通过 |
| T-16 | AC-08 | offlineRetryReturnsSameReceiptAndAttachesStagedPhotoOnce | backend/src/test/java/com/smartinspect/inspections/InspectionSubmissionTest.java | N/A（新增幂等测试） | 同标识重试返回同一回执且仅一份提交/照片 |
| T-17 | AC-20 | syncConflictShowsNewRepairAndRequiresExplicitConfirmation | backend/src/test/java/com/smartinspect/inspections/InspectionSubmissionTest.java | 未确认时 409 | confirmNewRepair 后创建第二张单 |
| T-18 | AC-10 | monthlyStatsMatchAcceptanceRatios | backend/src/test/java/com/smartinspect/catalog/StatsControllerTest.java | 首跑 LazyInitializationException | 修复事务边界后 90/80/20 全部通过 |
| T-19 | AC-17 | demoSeedIsIdempotentAndResetRequiresConfirmation | backend/src/test/java/com/smartinspect/catalog/CatalogManagementTest.java | 错误确认码 400 | seed 幂等、reset 清空业务数据 |
| T-21 | AC-15 | 后台业务流 Playwright | admin-web/tests/smoke.spec.ts | 初版 3 tests failed（端口/选择器） | 修正端口与选择器后 3 passed |
| T-24 | AC-29 | recoveryMarksSameDayAfterDeadlineAsSystemDelayed | backend/src/test/java/com/smartinspect/planning/PlanningTest.java | 旧口径按日期会漏标 | 按 windowEnd 标记 SYSTEM_DELAY |

## Verification

| Command | Exit Code | Result | Evidence |
|---|---|---|---|
| `mvn -q clean test`（backend） | 0 | PASS | 2026-12-27 21:40 全量后端测试通过，Flyway V25 |
| `npm run build`（admin-web） | 0 | PASS | 2026-12-27 21:41 vue-tsc 与 Vite 构建通过 |
| `npx playwright test` | 0 | PASS | 2026-12-27 21:41 3 passed，覆盖登录、建档、排程冲突、派修、统计下钻 |
| `npm test`（mini-program） | 0 | PASS | 2026-12-27 21:41 3 files / 5 tests 通过 |
| `npm run build:mp-weixin` | 0 | PASS | 2026-12-27 21:41 构建完成 |
| `mvn -q spring-boot:run` + CSRF health | 0 | PASS | 本地 API 启动，`/api/auth/csrf` 返回 200 |
| `docker compose config/build` | N/A | MANUAL | 当前机无 Docker；配置与固定镜像 digest 已交付 |
| `k6 run performance/k6-stats.js` | N/A | MANUAL | 当前机无 k6；每接口样本、p95、失败率阈值已配置 |
| iOS/Android 真机与两次五分钟录屏 | N/A | MANUAL | 缺少真机与录屏环境，未伪造通过 |

## Review

Fixed point: `4b825dc642cb6eb9a060e54bf8d69288fbee4904`

Review HEAD: `39adb2c48eae27d5c08bbda59d8f6ce76b7f0d94`

Review scope: `aa4b98191272c9441b55ad1a6f9fad9edf26d1ff561bd2d6e3db7662475ffccb`

Reviewed paths: backend、admin-web、mini-performance、docker-compose.yml、.env.example、Dockerfile、docs/demo、docs/delivery、docs/docker.md、performance；完整 changed_paths 已由 `review-state.json` 封存。

Excluded pre-existing paths: `.codex/hooks.json`、`.gitignore`、`AGENTS.md`、`SmartInspect-PRD.md`、docs harness/hooks/knowledge 基线文件。

### Standards

Verdict: `APPROVE`

最终 Standards 报告：

- STD-E01 PASS：`PlanningTest.partialPlanUpdateKeepsExistingEndDate` 覆盖部分更新保留 `validTo`；`InspectionPlan.update()` 非空保护与测试一致。
- 未发现新的阻断问题。Advisory：仅覆盖 `validTo`，未参数化覆盖窗口、频次、负责人等其他可选字段。

历次 MUST_FIX 轮次均已修复并复审：容器端口/镜像 digest、k6 分接口阈值、生成文件忽略、标签下载与安全删除、计划筛选/冲突/编辑、Playwright 业务流、ScheduleRunner 截止时间、计划部分更新回归。

### Spec

Verdict: `APPROVE`

最终 Spec 报告：

- SPEC-E01 PASS：Tasks 24/24 completed、Spec implemented，状态与实现一致。
- SPEC-E02 PASS：计划部分更新测试同时断言名称变更与原结束日期保留。
- SPEC-E03 PASS：实现与测试口径一致，无新 Spec 偏离或范围扩张。
- SPEC-E04 ADVISORY：建议后续参数化覆盖窗口、频率、负责人局部更新。

### Advisory Resolution

Choice: `keep_unfixed`

Advisory remediation rounds: `0`

按用户“继续继续”的持续执行指示，保留非阻断 Advisory，不修复并继续归档。稳定 ID：STD-A04、STD-A05、STD-B07、STD-C04、STD-C05、STD-D 系列、STD-E01、SPEC-B01、SPEC-C02、SPEC-C04、SPEC-D04、SPEC-D05、SPEC-E04。它们不改变本轮 APPROVE 结论。
