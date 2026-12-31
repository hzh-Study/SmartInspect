---
feature: smatr
spec_receipt_sha256: d7fc8b1cc8cc46fd517a79a768552e8a6a1229f5282f848b952ee129a6357bb0
tasks_receipt_sha256: c566fb5bba8c079915c10eb63d3b0d11ccb821ba196e6e0b6534cf094d23fadb
review_fixed_point: 586ff94f82b40f233d17a810b954ab0a539862b9
review_head: 586ff94f82b40f233d17a810b954ab0a539862b9
review_scope_sha256: 6f912b686470bf6fe6f609a9374fa5e9a4909de1ab9bc4d19ef8e05c373e14d6
review_mode: parallel_subagents
standards_verdict: APPROVE
spec_verdict: APPROVE
must_fix_rounds: 2
stage_trace:
  propose: completed
  apply: completed
  archive: completed
---

# smatr · Evidence

Repair revision: `R-01`

本报告记录当前工作区的最终验证和复审结果。真实微信平台、Docker、k6、备份恢复与演示录屏仍需相应环境下的实测证据。

## AC → Task → Result

| AC | Task | Result | Evidence |
|---|---|---|---|
| AC-01 | T-01, T-09 | PASS | `PlanningTest`、`ScheduleRunner` 与任务转派测试；自定义周期和逐级提醒口径已按 R-01 落实。 |
| AC-02 | T-02 | PASS | `RepairOrderTest`、`RepairMaterialScopeTest`：时限、筛选、结构化材料、评价、返修和范围校验。 |
| AC-03 | T-03 | PASS | `EquipmentAttachmentTest`、`CatalogManagementTest`：附件、保修、状态历史、停用/归档及标签相关行为。 |
| AC-04 | T-04 | PASS | `CatalogManagementTest`、`AiAssistantTest`：知识维护/检索权限、类别和业务范围过滤及 AI 引用。 |
| AC-05 | T-05 | PASS | `StatsControllerTest`：故障率、维修效率、人员工作量、筛选范围和导出字段。 |
| AC-06 | T-06 | MANUAL | `WechatNotificationDispatcherTest` 与通知 outbox 测试通过；真实微信凭据、订阅授权和真机投递待平台环境验证。 |
| AC-07 | T-07 | PASS | `AiVisionTest`、`AiAssistantTest`、`WebhookDeliveryTest` 和运营/配额测试；既有 `smartinspect-v2` 任务表保留。 |
| AC-08 | T-08 | MANUAL | 本地自动化验证完成；Docker、k6、真机、备份恢复与演示录屏缺少目标环境，未记作通过。 |
| AC-09 | T-01, T-02, T-09 | PASS | `InspectionSubmissionTest`、`PlanningTest` 和租户/幂等回归测试；保留巡检员自主报修、离线重试去重约束。 |

## TDD Evidence

| Task | AC | Test | Test File | RED | GREEN |
|---|---|---|---|---|---|
| T-01 | AC-01 | `intervalWeekPlanUsesCalendarWeeksAndSelectedWeekdays`; `overdueEscalationExcludesRecentlyMissedTasks` | `backend/src/test/java/com/smartinspect/planning/PlanningTest.java` | 本轮报告未保留初次失败输出。 | 全量后端测试通过；自定义周期和超时升级用例通过。 |
| T-02 | AC-02 | `administratorCanSetPriorityAndDeadlines`; `reporterCanRateCompletedRepairOnce`; `completedRepairCanCreateLinkedRework`; `repairWorkStoresStructuredPartsAndConsumables` | `backend/src/test/java/com/smartinspect/repairs/RepairOrderTest.java` | 本轮报告未保留初次失败输出。 | 全量后端测试通过；工单时限、评价、返修和结构化材料用例通过。 |
| T-04 | AC-04 | `knowledgeBaseSupportsTypeCategoryAndKeywordSearchWhileWriteIsAdminOnly`; `knowledgeArticlesAreFilteredByTheReadersEquipmentDepartmentAndLocationScope` | `backend/src/test/java/com/smartinspect/catalog/CatalogManagementTest.java`; `backend/src/test/java/com/smartinspect/catalog/AiAssistantTest.java` | 范围策略修复前出现默认巡检员类别不可见；已在 V79 策略调整后复测。 | 两项目标用例及最终全量后端测试通过。 |
| T-05 | AC-05 | `StatsControllerTest` | `backend/src/test/java/com/smartinspect/catalog/StatsControllerTest.java` | 本轮报告未保留初次失败输出。 | 全量后端测试通过；指标和人员工作量断言通过。 |
| T-06 | AC-06 | `sendsOnlyConsentedOutboxMessageAndConsumesOneTimeConsent`; `bindsExchangedMiniProgramIdentityToAuthenticatedUser`; `overdueRepairTargetsCreateOneIdempotentSubscriptionEvent` | `backend/src/test/java/com/smartinspect/repairs/WechatNotificationDispatcherTest.java` | 本轮报告未保留初次失败输出。 | outbox 幂等、授权消费、身份绑定和逾期事件用例通过。 |
| T-07 | AC-07 | `failedVisionRequestCanRetryTheSameImageAndRequestIdWithoutDoubleCharging`; `configuredAssistantReturnsOnlyCitedTenantEvidenceAndAccountsUsage` | `backend/src/test/java/com/smartinspect/ai/AiVisionTest.java`; `backend/src/test/java/com/smartinspect/catalog/AiAssistantTest.java` | 视觉/AI 原有失败路径曾由既有测试捕获；本轮无新增 RED 输出。 | 目标用例和全量后端测试通过。 |
| T-08 | AC-08 | 可用环境验收清单 | `docs/local-startup.md` | N/A：无 Docker、k6、微信真机、备份目标环境或录屏环境。 | 已将不可运行项目保留为 MANUAL，未伪造环境验收。 |
| T-09 | AC-01 | `RequestTransactionBoundaryTest.releasesDatabaseTransactionForExternalCallAndRestoresTenantContext` | `backend/src/test/java/com/smartinspect/RequestTransactionBoundaryTest.java` | 修复前失败输出未作为独立 RED 证据保存。 | 目标测试通过：外部调用期间无活动事务，返回后恢复企业/员工 RLS 上下文。 |

## Verification

| Command | Exit Code | Result | Evidence |
|---|---:|---|---|
| `mvn -q '-Dspring.flyway.validate-on-migrate=false' '-Dtest=RequestTransactionBoundaryTest,AiVisionTest,AiAssistantTest' test` (`backend`) | 0 | PASS | 3 测试类、11 项测试通过；包括请求事务释放/恢复及 AI 调用回归。 |
| `mvn -q '-Dspring.flyway.validate-on-migrate=false' test` (`backend`) | 0 | PASS | PostgreSQL 17.12、Flyway schema V79；17 测试类、96 项测试，0 failures、0 errors、0 skipped。验证参数用于隔离测试库中已存在的 V65/V66 checksum 差异。 |
| `npm run build` (`admin-web`) | 0 | PASS | 管理端 TypeScript/Vite 构建完成；现存 ElementPlus chunk size 提示不影响构建。 |
| `npx playwright test` (`admin-web`) | 0 | PASS | 8/8 浏览器测试通过，含 API 凭据与 webhook 创建请求方法检查。 |
| `npm test` (`mini-program`) | 0 | PASS | 3 个测试文件、7 项测试通过。 |
| `npm run build:mp-weixin` (`mini-program`) | 0 | PASS | 微信小程序构建完成；此项不代表真实微信平台投递或真机验收。 |
| `git diff --check` | 0 | PASS | 无 whitespace error；Git 提示 `admin-web/test-results/.last-run.json` 的既有换行格式可能转换，本轮未还原该文件。 |
| `python docs/harness/linters/invariant-check.py` | 0 | PASS | 检查入口运行；当前项目没有可自动执行的不变量检查，按 Harness 规则完成人工核对。 |
| `python docs/harness/linters/spec-sync-check.py` | 0 | PASS | 检出 `smatr` 与 `smartinspect-v2` 的 tasks 工件。 |

## Review

Fixed point: `586ff94f82b40f233d17a810b954ab0a539862b9`

Review HEAD: `586ff94f82b40f233d17a810b954ab0a539862b9`

Review scope: `6f912b686470bf6fe6f609a9374fa5e9a4909de1ab9bc4d19ef8e05c373e14d6`

Reviewed paths (113): `admin-web/package-lock.json`, `admin-web/package.json`, `admin-web/src/ApiCredentialsPanel.vue`, `admin-web/src/App.vue`, `admin-web/src/AuditPanel.vue`, `admin-web/src/BillingPanel.vue`, `admin-web/src/CatalogPanel.vue`, `admin-web/src/DispatchPanel.vue`, `admin-web/src/KnowledgePanel.vue`, `admin-web/src/PlanPanel.vue`, `admin-web/src/WebhooksPanel.vue`, `admin-web/src/style.css`, `admin-web/tests/smoke.spec.ts`, `backend/pom.xml`, `backend/src/main/java/com/smartinspect/PlanQuotaService.java`, `backend/src/main/java/com/smartinspect/RequestTransactionBoundary.java`, `backend/src/main/java/com/smartinspect/SecurityConfiguration.java`, `backend/src/main/java/com/smartinspect/ai/AiAssistantController.java`, `backend/src/main/java/com/smartinspect/ai/AiTextProvider.java`, `backend/src/main/java/com/smartinspect/ai/AiVisionController.java`, `backend/src/main/java/com/smartinspect/ai/AiWorkAssistantController.java`, `backend/src/main/java/com/smartinspect/ai/OpenAiCompatibleTextProvider.java`, `backend/src/main/java/com/smartinspect/auth/AdminAccountController.java`, `backend/src/main/java/com/smartinspect/auth/ApiCredentialController.java`, `backend/src/main/java/com/smartinspect/auth/AuditLogController.java`, `backend/src/main/java/com/smartinspect/auth/AuthController.java`, `backend/src/main/java/com/smartinspect/auth/BillingController.java`, `backend/src/main/java/com/smartinspect/auth/Enterprise.java`, `backend/src/main/java/com/smartinspect/auth/PlatformController.java`, `backend/src/main/java/com/smartinspect/auth/TrialRegistrationController.java`, `backend/src/main/java/com/smartinspect/catalog/CatalogController.java`, `backend/src/main/java/com/smartinspect/catalog/DeviceCategoryRepository.java`, `backend/src/main/java/com/smartinspect/catalog/Equipment.java`, `backend/src/main/java/com/smartinspect/catalog/KnowledgeArticle.java`, `backend/src/main/java/com/smartinspect/catalog/KnowledgeArticleRepository.java`, `backend/src/main/java/com/smartinspect/catalog/KnowledgeController.java`, `backend/src/main/java/com/smartinspect/catalog/OpenApiController.java`, `backend/src/main/java/com/smartinspect/integrations/JdkWebhookTransport.java`, `backend/src/main/java/com/smartinspect/integrations/WebhookController.java`, `backend/src/main/java/com/smartinspect/integrations/WebhookDeliveryService.java`, `backend/src/main/java/com/smartinspect/integrations/WebhookSecretBox.java`, `backend/src/main/java/com/smartinspect/integrations/WebhookTransport.java`, `backend/src/main/java/com/smartinspect/planning/InspectionPlan.java`, `backend/src/main/java/com/smartinspect/planning/InspectionTaskRepository.java`, `backend/src/main/java/com/smartinspect/planning/OpenInspectionApiController.java`, `backend/src/main/java/com/smartinspect/planning/PlanningController.java`, `backend/src/main/java/com/smartinspect/planning/ScheduleRunner.java`, `backend/src/main/java/com/smartinspect/repairs/MetricsQuestionController.java`, `backend/src/main/java/com/smartinspect/repairs/NotificationController.java`, `backend/src/main/java/com/smartinspect/repairs/OpenRepairApiController.java`, `backend/src/main/java/com/smartinspect/repairs/RepairDeadlineNotifier.java`, `backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java`, `backend/src/main/java/com/smartinspect/repairs/RepairOrder.java`, `backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java`, `backend/src/main/java/com/smartinspect/repairs/RepairOrderRepository.java`, `backend/src/main/java/com/smartinspect/repairs/RepairWork.java`, `backend/src/main/java/com/smartinspect/repairs/StatsController.java`, `backend/src/main/java/com/smartinspect/repairs/WechatNotificationDispatcher.java`, `backend/src/main/java/com/smartinspect/repairs/WechatSubscriptionClient.java`, `backend/src/main/java/com/smartinspect/repairs/WorkMaterial.java`, `backend/src/main/resources/application.properties`, `backend/src/main/resources/db/migration/V49__inspection_plan_interval.sql`, `backend/src/main/resources/db/migration/V50__inspection_task_transfer.sql`, `backend/src/main/resources/db/migration/V51__inspection_task_transfer_rls.sql`, `backend/src/main/resources/db/migration/V52__inspection_task_transfer_cleanup.sql`, `backend/src/main/resources/db/migration/V53__repair_service_targets.sql`, `backend/src/main/resources/db/migration/V54__repair_rating.sql`, `backend/src/main/resources/db/migration/V55__repair_rework.sql`, `backend/src/main/resources/db/migration/V56__repair_work_materials.sql`, `backend/src/main/resources/db/migration/V57__equipment_status_history.sql`, `backend/src/main/resources/db/migration/V58__equipment_warranty.sql`, `backend/src/main/resources/db/migration/V59__equipment_attachment.sql`, `backend/src/main/resources/db/migration/V60__repair_device_status_history.sql`, `backend/src/main/resources/db/migration/V61__harden_repair_status_history.sql`, `backend/src/main/resources/db/migration/V62__repair_status_history_scope_compat.sql`, `backend/src/main/resources/db/migration/V63__equipment_knowledge_base.sql`, `backend/src/main/resources/db/migration/V64__operation_audit_and_message_preferences.sql`, `backend/src/main/resources/db/migration/V65__repair_user_notification_outbox.sql`, `backend/src/main/resources/db/migration/V66__harden_notification_trigger_search_path.sql`, `backend/src/main/resources/db/migration/V67__enterprise_trial_lifecycle.sql`, `backend/src/main/resources/db/migration/V68__subscription_quota_and_simulated_billing.sql`, `backend/src/main/resources/db/migration/V69__ai_vision_review_submission.sql`, `backend/src/main/resources/db/migration/V70__repair_work_assistant_fields.sql`, `backend/src/main/resources/db/migration/V71__enterprise_api_credentials.sql`, `backend/src/main/resources/db/migration/V72__webhook_subscriptions_and_delivery.sql`, `backend/src/main/resources/db/migration/V73__fix_webhook_event_match.sql`, `backend/src/main/resources/db/migration/V74__webhook_delivery_claims.sql`, `backend/src/main/resources/db/migration/V75__wechat_subscription_delivery.sql`, `backend/src/main/resources/db/migration/V76__scope_knowledge_and_repair_deadline_notifications.sql`, `backend/src/main/resources/db/migration/V77__knowledge_default_role_visibility.sql`, `backend/src/main/resources/db/migration/V78__knowledge_default_business_permission.sql`, `backend/src/main/resources/db/migration/V79__knowledge_default_scope_permission.sql`, `backend/src/test/java/com/smartinspect/RequestTransactionBoundaryTest.java`, `backend/src/test/java/com/smartinspect/ai/AiVisionTest.java`, `backend/src/test/java/com/smartinspect/auth/OrganizationManagementTest.java`, `backend/src/test/java/com/smartinspect/catalog/AiAssistantTest.java`, `backend/src/test/java/com/smartinspect/catalog/CatalogManagementTest.java`, `backend/src/test/java/com/smartinspect/catalog/EquipmentAttachmentTest.java`, `backend/src/test/java/com/smartinspect/catalog/StatsControllerTest.java`, `backend/src/test/java/com/smartinspect/inspections/InspectionSubmissionTest.java`, `backend/src/test/java/com/smartinspect/integrations/WebhookDeliveryTest.java`, `backend/src/test/java/com/smartinspect/planning/PlanningTest.java`, `backend/src/test/java/com/smartinspect/repairs/RepairMaterialScopeTest.java`, `backend/src/test/java/com/smartinspect/repairs/RepairOrderTest.java`, `backend/src/test/java/com/smartinspect/repairs/WechatNotificationDispatcherTest.java`, `docker-compose.yml`, `docs/local-startup.md`, `docs/specs/active/smartinspect-v2/tasks.md`, `mini-program/src/pages.json`, `mini-program/src/pages/ai-inspection/index.vue`, `mini-program/src/pages/knowledge/index.vue`, `mini-program/src/pages/login/index.vue`, `mini-program/src/pages/workbench/index.vue`.

Excluded pre-existing paths: none (per frozen review scope).

### Standards

Verdict: `APPROVE`

Final Standards review: no remaining MUST_FIX or Advisory. `STD-A04` is resolved: `RequestTransactionBoundary` commits the request-owned transaction before external AI model calls, then opens a new transaction and restores enterprise, employee, permission, and system RLS settings. `SecurityConfiguration` commits or rolls back the resumed transaction after the request and clears the thread-local context in `finally`. Text QA/diagnosis, vision recognition, and work-order draft provider calls all use this boundary. The targeted boundary test verifies there is no active transaction during the external operation and the tenant context is restored afterward.

### Spec

Verdict: `APPROVE`

Final Spec review: no new finding. Prior SPEC-A05/A06 reporting and subscription delivery, and SPEC-A07/A08 knowledge scope and repair deadline event delivery, remain implemented and covered by tests. Real WeChat device/platform, Docker, k6, and backup/restore verification remain MANUAL and are not represented as passed.

### Advisory Resolution

Choice: `fix_all`

Advisory remediation rounds: `1`

User authorized remediation of the sole advisory `STD-A04`. The request transaction boundary was added for all synchronous AI provider operations. Targeted verification and the full backend suite passed, followed by a fresh review scope and full parallel Standards + Spec review. Both final verdicts are `APPROVE`; no Advisory remains.
