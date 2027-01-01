# 数据模型清单

> 生成时间：2027-01-01  
> 数据表总数：47 张  
> 数据源：PostgreSQL（`spring.datasource.url`），Flyway SQL migrations 为当前 schema 权威来源；Hibernate `ddl-auto=validate`。本清单合并 V1–V79 的建表与后续变更，列出的字段为核心字段，完整字段类型、默认值、约束及历史变更以对应迁移文件为准。

## 持久化证据

- `backend/src/main/resources/application.properties` 配置 PostgreSQL JDBC URL、用户名和密码。
- `backend/pom.xml` 声明 Spring Data JPA、Spring Boot Flyway 和 PostgreSQL JDBC 驱动依赖。
- `backend/src/main/resources/db/migration/` 含 V1–V79 Flyway SQL；存在明确的 `CREATE TABLE`、`ALTER TABLE`、索引、外键及 RLS 语句。
- Java 持久化由 Spring Data Repository/JPA 与 `JdbcTemplate` 混用；迁移 SQL 是字段清单的主要证据。

## 1. 表清单总览

| 序号 | 表名 | 业务模块 | 核心字段 / 关键关系 |
|---:|---|---|---|
| 1 | `app_user` | 账号与组织 | id, enterprise_code, employee_no, name, role, enabled, department_id, wechat_openid |
| 2 | `app_user_role` | 账号与组织 | user_id → app_user.id, role |
| 3 | `enterprise` | 账号与组织 | code, name, enabled, trial_plan, trial_ends_at, ai_monthly_limit |
| 4 | `department` | 账号与组织 | id, enterprise_code → enterprise.code, parent_id |
| 5 | `custom_role` | 账号与组织 | id, enterprise_code, name |
| 6 | `custom_role_permission` | 账号与组织 | role_id → custom_role.id, permission |
| 7 | `custom_role_department` | 账号与组织 | role_id → custom_role.id, department_id → department.id |
| 8 | `custom_role_location` | 账号与组织 | role_id → custom_role.id, location_id → facility_location.id |
| 9 | `app_user_custom_role` | 账号与组织 | user_id → app_user.id, role_id → custom_role.id |
| 10 | `administrator_guard` | 账号与组织 | id |
| 11 | `account_audit` | 账号与组织 | id, employee_no, actor, action, created_at |
| 12 | `enterprise_api_credential` | 集成与审计 | id, enterprise_code, secret_sha256, scopes, revoked_at |
| 13 | `operation_audit` | 集成与审计 | id, enterprise_code, employee_no, request_path, response_status |
| 14 | `facility_location` | 设备台账 | id, name, parent_id → facility_location.id |
| 15 | `facility_location_path` | 设备台账 | enterprise_code → enterprise.code, ancestor_id, descendant_id |
| 16 | `device_category` | 设备台账 | id, name, enterprise_code |
| 17 | `equipment` | 设备台账 | id, enterprise_code, code, category_id, location_id, owner_employee_no, status, repair_status |
| 18 | `inspection_item` | 设备台账 | id, equipment_id → equipment.id, name, standard, sort_order |
| 19 | `equipment_status_event` | 设备台账 | id, equipment_id → equipment.id, previous_status, new_status, actor_employee_no |
| 20 | `equipment_attachment` | 设备台账 | id, equipment_id → equipment.id, kind, object_key, uploaded_by |
| 21 | `knowledge_article` | 设备台账 | id, enterprise_code, category_id → device_category.id, article_type, title, active |
| 22 | `inspection_plan` | 巡检计划 | id, name, frequency, recurrence_interval, valid_from, assignee_employee_no |
| 23 | `plan_equipment` | 巡检计划 | id, plan_id → inspection_plan.id, equipment_id → equipment.id |
| 24 | `inspection_task` | 巡检计划 | id, plan_id → inspection_plan.id, equipment_id → equipment.id, execute_date, status |
| 25 | `task_item_snapshot` | 巡检计划 | id, task_id → inspection_task.id, name, standard, sort_order |
| 26 | `schedule_failure` | 巡检计划 | id, plan_id → inspection_plan.id, equipment_id → equipment.id, execute_date, resolved |
| 27 | `inspection_task_transfer` | 巡检计划 | id, task_id → inspection_task.id, previous_employee_no, new_employee_no, transferred_at |
| 28 | `inspection_submission` | 巡检记录 | id, task_id → inspection_task.id (unique), employee_no, submitted_at, client_submission_id |
| 29 | `inspection_submission_item` | 巡检记录 | id, submission_id → inspection_submission.id, task_item_snapshot_id, outcome, decision, repair_ticket_no |
| 30 | `inspection_submission_photo` | 巡检记录 | id, task_id → inspection_task.id, submission_id → inspection_submission.id, upload_id, object_key, used |
| 31 | `inspection_followup` | 巡检记录 | id, item_id → inspection_submission_item.id (unique), decision, repair_ticket_no |
| 32 | `repair_order` | 维修工单 | id, ticket_no, equipment_id → equipment.id, reporter_employee_no, technician_employee_no, status, priority |
| 33 | `repair_follower` | 维修工单 | repair_id → repair_order.id, employee_no |
| 34 | `repair_update` | 维修工单 | id, repair_id → repair_order.id, employee_no, description |
| 35 | `repair_event` | 维修工单 | id, repair_id → repair_order.id, employee_no, event_type, detail |
| 36 | `repair_work` | 维修工单 | id, repair_id → repair_order.id, technician, cause, resolution, minutes, summary, classification |
| 37 | `repair_work_photo` | 维修工单 | work_id → repair_work.id, object_key |
| 38 | `repair_work_material` | 维修工单 | work_id → repair_work.id, material_order, kind, name, quantity |
| 39 | `staged_work_photo` | 维修工单 | id, repair_id → repair_order.id, upload_id, content_sha256, object_key, used |
| 40 | `message_subscription` | 通知与集成 | id, enterprise_code, employee_no, event_type, consented |
| 41 | `notification_outbox` | 通知与集成 | id, enterprise_code, employee_no, event_type, ticket_no, delivery_state |
| 42 | `webhook_subscription` | 通知与集成 | id, enterprise_code, provider, delivery_url, event_types, active |
| 43 | `webhook_delivery` | 通知与集成 | id, subscription_id → webhook_subscription.id, event_type, payload, status, attempts |
| 44 | `subscription_plan` | 订阅计费 | plan_code, device_limit, user_limit, ai_monthly_limit |
| 45 | `ai_usage_event` | 订阅计费 | id, enterprise_code, employee_no, feature, request_id, units |
| 46 | `billing_invoice` | 订阅计费 | id, enterprise_code, billing_month, plan_code → subscription_plan.plan_code, status |
| 47 | `ai_vision_submission` | AI 视觉 | id, enterprise_code, employee_no, request_id, object_key, review_state |

## 2. 表字段详情

下表按业务职责列出各表主键、外键和关键业务字段；迁移中新增的字段（例如租户列、状态历史、重试与审计字段）已并入总览。PostgreSQL 类型、NULL、默认值、唯一约束和检查约束应以 `backend/src/main/resources/db/migration/V*.sql` 的最终迁移序列为准，避免将迁移初始定义误作最终 schema。

| 表 | 关键字段定义（类型 / 约束） |
|---|---|
| `app_user` | id, enterprise_code, employee_no, name, role, enabled, department_id, wechat_openid |
| `app_user_role` | user_id → app_user.id, role |
| `enterprise` | code, name, enabled, trial_plan, trial_ends_at, ai_monthly_limit |
| `department` | id, enterprise_code → enterprise.code, parent_id |
| `custom_role` | id, enterprise_code, name |
| `custom_role_permission` | role_id → custom_role.id, permission |
| `custom_role_department` | role_id → custom_role.id, department_id → department.id |
| `custom_role_location` | role_id → custom_role.id, location_id → facility_location.id |
| `app_user_custom_role` | user_id → app_user.id, role_id → custom_role.id |
| `administrator_guard` | id |
| `account_audit` | id, employee_no, actor, action, created_at |
| `enterprise_api_credential` | id, enterprise_code, secret_sha256, scopes, revoked_at |
| `operation_audit` | id, enterprise_code, employee_no, request_path, response_status |
| `facility_location` | id, name, parent_id → facility_location.id |
| `facility_location_path` | enterprise_code → enterprise.code, ancestor_id, descendant_id |
| `device_category` | id, name, enterprise_code |
| `equipment` | id, enterprise_code, code, category_id, location_id, owner_employee_no, status, repair_status |
| `inspection_item` | id, equipment_id → equipment.id, name, standard, sort_order |
| `equipment_status_event` | id, equipment_id → equipment.id, previous_status, new_status, actor_employee_no |
| `equipment_attachment` | id, equipment_id → equipment.id, kind, object_key, uploaded_by |
| `knowledge_article` | id, enterprise_code, category_id → device_category.id, article_type, title, active |
| `inspection_plan` | id, name, frequency, recurrence_interval, valid_from, assignee_employee_no |
| `plan_equipment` | id, plan_id → inspection_plan.id, equipment_id → equipment.id |
| `inspection_task` | id, plan_id → inspection_plan.id, equipment_id → equipment.id, execute_date, status |
| `task_item_snapshot` | id, task_id → inspection_task.id, name, standard, sort_order |
| `schedule_failure` | id, plan_id → inspection_plan.id, equipment_id → equipment.id, execute_date, resolved |
| `inspection_task_transfer` | id, task_id → inspection_task.id, previous_employee_no, new_employee_no, transferred_at |
| `inspection_submission` | id, task_id → inspection_task.id (unique), employee_no, submitted_at, client_submission_id |
| `inspection_submission_item` | id, submission_id → inspection_submission.id, task_item_snapshot_id, outcome, decision, repair_ticket_no |
| `inspection_submission_photo` | id, task_id → inspection_task.id, submission_id → inspection_submission.id, upload_id, object_key, used |
| `inspection_followup` | id, item_id → inspection_submission_item.id (unique), decision, repair_ticket_no |
| `repair_order` | id, ticket_no, equipment_id → equipment.id, reporter_employee_no, technician_employee_no, status, priority |
| `repair_follower` | repair_id → repair_order.id, employee_no |
| `repair_update` | id, repair_id → repair_order.id, employee_no, description |
| `repair_event` | id, repair_id → repair_order.id, employee_no, event_type, detail |
| `repair_work` | id, repair_id → repair_order.id, technician, cause, resolution, minutes, summary, classification |
| `repair_work_photo` | work_id → repair_work.id, object_key |
| `repair_work_material` | work_id → repair_work.id, material_order, kind, name, quantity |
| `staged_work_photo` | id, repair_id → repair_order.id, upload_id, content_sha256, object_key, used |
| `message_subscription` | id, enterprise_code, employee_no, event_type, consented |
| `notification_outbox` | id, enterprise_code, employee_no, event_type, ticket_no, delivery_state |
| `webhook_subscription` | id, enterprise_code, provider, delivery_url, event_types, active |
| `webhook_delivery` | id, subscription_id → webhook_subscription.id, event_type, payload, status, attempts |
| `subscription_plan` | plan_code, device_limit, user_limit, ai_monthly_limit |
| `ai_usage_event` | id, enterprise_code, employee_no, feature, request_id, units |
| `billing_invoice` | id, enterprise_code, billing_month, plan_code → subscription_plan.plan_code, status |
| `ai_vision_submission` | id, enterprise_code, employee_no, request_id, object_key, review_state |

### 索引与约束摘要

- 唯一约束/索引：账号员工号及（企业、员工号）；设备（企业、设备编码）；类别（企业、名称）；巡检提交的任务与非空客户端提交号；维修工单号；自定义角色授权关联；AI 请求幂等键；通知事件键；以及各表迁移内声明的主键、外键和唯一约束。
- 常用显式索引：巡检任务执行人/日期、巡检提交员工/提交时间、维修报修人/创建时间、部门企业、设备巡检项顺序、知识文章检索、操作审计查询、通知所有者/时间、AI 用量月份、AI 视觉所有者/时间、有效 API 凭据、待投递 webhook 和通知 outbox 重试。
- PostgreSQL 行级安全策略（RLS）用于租户或所有者隔离；迁移中还定义触发器用于企业上下文注入与通知/集成投递。

### 分库分表与数据源

未发现 ShardingSphere 或自定义分表路由配置。数据源为单一 PostgreSQL JDBC 数据源；无 `@DS` 或多 DataSource 配置证据。租户隔离由企业字段与 RLS 策略实现，不属于分库分表。

### 迁移来源

全部 schema 事实来自 `backend/src/main/resources/db/migration/V1__*.sql` 至 `V79__*.sql`。实体/Repository 在 Java 中与迁移定义并存，迁移序列优先；数据库配置与有效依赖见 `backend/src/main/resources/application.properties` 和 `backend/pom.xml`。

*共计 47 张表。*
