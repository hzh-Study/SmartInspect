---
feature: SmartInspect-PRD.md
spec_receipt_sha256: 095a77838a5864b9e64a0e435572897e2e75292b927eb90812a526c0eaa30294
tasks_receipt_sha256: 5ca3e3061b35a74f93a989e1a0bcc1045279f59d75c498d9e996d806b19491b3
review_fixed_point: 785b1bda2c7e275bb22754555843c7179c4de6e2
review_head: 785b1bda2c7e275bb22754555843c7179c4de6e2
review_scope_sha256: 658da3832118166f5da3d7d2f1710c978e3ffa1cf0e8ab5e34bb957a71e68195
review_mode: parallel_subagents
standards_verdict: APPROVE
spec_verdict: APPROVE
must_fix_rounds: 0
stage_trace:
  propose: completed
  apply: completed
  archive: completed
---

# SmartInspect-PRD.md · Evidence

Repair revision: `R-01`

## AC → Task → Result

| AC | Task | Result | Evidence |
|---|---|---|---|
| AC-01, AC-02 | T-01 | PASS | `EnterpriseLoginTest`, `FirstLoginTest`; enterprise-scoped identity and login validation |
| AC-03, AC-04 | T-03 | PASS | `OrganizationManagementTest`; department, location, custom role and assignment coverage |
| AC-05, AC-06 | T-04 | PASS | `OrganizationManagementTest`, `AccountManagementTest`, `CatalogManagementTest`, `RepairOrderTest`; same-role function and both scopes, direct read/write and attachment access denial, preserved business constraints |
| AC-07 | T-02 | PASS | `EnterpriseMigrationTest`; default-enterprise migration and preserved links |
| AC-08, AC-09 | T-05 | PASS | `offline-store.test.ts` and full backend suite; tenant/account cache isolation, safe legacy migration, retry and duplicate-submit coverage |
| AC-10 | T-06, T-07 | PASS | Backend integration suite on isolated PostgreSQL using non-superuser `smartinspect_app`; ownership transfer and personnel-scope tests |

环境缺口：微信真机、Docker 容器重建/备份恢复和 k6 性能采样未在本轮执行；按 Spec 的 Testing Decisions 保留为独立环境验收事项。管理端 Playwright 与小程序构建属于模拟/自动化证据，不替代真机验收。

## TDD Evidence

| Task | AC | Test | Test File | RED | GREEN |
|---|---|---|---|---|---|
| T-04 | AC-05, AC-06 | `businessReadsRequireOneRoleWithPermissionAndBothMatchingScopes` | `backend/src/test/java/com/smartinspect/auth/OrganizationManagementTest.java` | Scoped plan creation was rejected by RLS before matching write scope was added. | Targeted non-superuser scope test passed after plan and child-location write policies were added. |
| T-05 | AC-08 | Offline enterprise isolation, legacy migration, and unknown-owner preservation tests | `mini-program/src/offline-store.test.ts` | 4 of 5 tests failed against the previous employee-only store API. | 5 of 5 tests passed with enterprise+employee namespace and conservative legacy migration. |

## Verification

| Command | Exit Code | Result | Evidence |
|---|---:|---|---|
| `mvn -q test` (`backend`; isolated PostgreSQL `helix_rls`, role `smartinspect_app`, NOBYPASSRLS) | 0 | PASS | Full backend integration and unit suite; 56 tests reported in the final run. |
| `npm run build` (`admin-web`) | 0 | PASS | Production Vue/Vite build completed. |
| `npx playwright test` (`admin-web`) | 0 | PASS | 6/6 smoke tests passed. |
| `npm test` (`mini-program`) | 0 | PASS | 3 test files, 7 tests passed. |
| `npm run build:mp-weixin` (`mini-program`) | 0 | PASS | WeChat mini-program build completed. |
| `git diff --check` | 0 | PASS | No whitespace errors; Git emitted only its existing LF-to-CRLF normalization warnings. |
| `workflow.py validate-tasks --feature SmartInspect-PRD.md --stage apply` | 0 | PASS | All 7 tasks completed and `next_task: null`. |
| `workflow.py validate-tasks --feature SmartInspect-PRD.md --stage archive` | 0 | PASS | Current Spec/Tasks receipts captured above; all tasks completed. |
| `docs/harness/linters/invariant-check.py` | 0 | PASS | No automated business rules are registered; manual constraints were covered by integration tests and dual-axis review. |
| `docs/harness/linters/spec-sync-check.py` | 0 | PASS | Active feature has Spec and Tasks; no missing-report warning after Evidence creation. |
| `workflow.py archive-preflight --feature SmartInspect-PRD.md --plugin-core apply.finalize` | 0 | PASS | `ready: true`, 7 tasks complete, Evidence and review receipts accepted. |

## Review

Fixed point: `785b1bda2c7e275bb22754555843c7179c4de6e2`

Review HEAD: `785b1bda2c7e275bb22754555843c7179c4de6e2`

Review scope: `658da3832118166f5da3d7d2f1710c978e3ffa1cf0e8ab5e34bb957a71e68195`

Reviewed paths:

- `admin-web/src/App.vue`, `admin-web/src/OrganizationPanel.vue`, `admin-web/test-results/.last-run.json`, `admin-web/tests/smoke.spec.ts`
- `backend/src/main/java/com/smartinspect/SecurityConfiguration.java`
- `backend/src/main/java/com/smartinspect/auth/AdminAccountController.java`, `AppUser.java`, `AppUserRepository.java`, `AuthController.java`, `Department.java`, `DepartmentRepository.java`, `Enterprise.java`, `EnterpriseRepository.java`, `OrganizationController.java`, `PlatformController.java`
- `backend/src/main/java/com/smartinspect/catalog/CatalogController.java`, `DeviceCategory.java`, `DeviceCategoryRepository.java`, `Equipment.java`, `FacilityLocation.java`, `FacilityLocationRepository.java`
- `backend/src/main/java/com/smartinspect/planning/InspectionPlan.java`, `PlanningController.java`, `ScheduleRunner.java`
- `backend/src/main/resources/db/migration/V26__account_enterprise.sql`, `V27__enterprise_registry.sql`, `V28__enterprise_employee_identity.sql`, `V29__legacy_business_enterprise.sql`, `V30__departments.sql`, `V31__custom_roles.sql`, `V32__account_department.sql`, `V33__default_department.sql`, `V34__tenant_row_security.sql`, `V35__tenant_catalog_uniqueness.sql`, `V36__business_permission_scope_rls.sql`, `V37__legacy_role_permission_compatibility.sql`, `V38__trusted_admin_and_system_rls.sql`, `V39__default_business_compatibility.sql`, `V40__location_scope_rls.sql`, `V41__location_scope_closure.sql`, `V42__scoped_plan_creation.sql`, `V43__plan_insert_return_scope.sql`, `V44__scoped_location_creation.sql`, `V45__seed_location_path_before_insert.sql`, `V46__location_insert_return_scope.sql`, `V47__incremental_location_path_refresh.sql`, `V48__admin_plan_rls_bypass.sql`
- `backend/src/test/java/com/smartinspect/auth/AccountManagementTest.java`, `EnterpriseLoginTest.java`, `EnterpriseMigrationTest.java`, `FirstLoginTest.java`, `OrganizationManagementTest.java`; `backend/src/test/java/com/smartinspect/catalog/CatalogManagementTest.java`, `StatsControllerTest.java`; `backend/src/test/java/com/smartinspect/inspections/InspectionSubmissionTest.java`; `backend/src/test/java/com/smartinspect/planning/PlanningTest.java`; `backend/src/test/java/com/smartinspect/repairs/RepairOrderTest.java`
- `mini-program/src/offline-store.test.ts`, `mini-program/src/offline-store.ts`, `mini-program/src/pages/login/index.vue`, `mini-program/src/pages/workbench/index.vue`

Excluded pre-existing paths: `.codex/hooks.json`, `AGENTS.md`, `docs/.helixharness-init-state.json`, `docs/knowledge/api/auth-api.md`, `docs/knowledge/api/catalog-api.md`, `docs/knowledge/api/demo-api.md`, `docs/knowledge/api/index.md`, `docs/knowledge/api/inspections-api.md`, `docs/knowledge/api/planning-api.md`, `docs/knowledge/api/repairs-api.md`, `docs/knowledge/architecture.md`, `docs/knowledge/database/er.md`, `docs/knowledge/database/index.md`, `docs/knowledge/domain-model.md`, `docs/knowledge/service-boundary.md`, `docs/knowledge/service-meta.yaml`.

### Standards

Verdict: `APPROVE`

Parallel read-only Standards review found no concrete repository-standard violations or significant test-code risks. Findings: none.

### Spec

Verdict: `APPROVE`

Parallel read-only Spec review found no evidenced missing, incorrect, or out-of-scope behavior against AC-01–AC-10 and D-01–D-07. Findings: none.

### Advisory Resolution

Choice: `none`

Advisory remediation rounds: `0`

No Advisory findings were reported. No Must Fix rounds were needed.
