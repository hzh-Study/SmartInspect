# 数据模型清单

> 生成时间：2026-12-27
> 数据表总数：24 张
> 数据源：PostgreSQL（`spring.datasource`，Flyway 迁移启用）

## 1. 表清单总览

| 序号 | 表名 | 中文名称 | 核心字段 | 分库分表 | 数据源 | 所属模块 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | app_user | 应用用户表 | id, employee_no, name, enabled | 无 | default（PostgreSQL） | 用户与权限 |
| 2 | app_user_role | 用户角色关联表 | user_id, role | 无 | default（PostgreSQL） | 用户与权限 |
| 3 | administrator_guard | 管理员保护锁表 | id | 无 | default（PostgreSQL） | 用户与权限 |
| 4 | account_audit | 账号审计表 | id, employee_no, actor, action | 无 | default（PostgreSQL） | 用户与权限 |
| 5 | facility_location | 设施位置表 | id, name, parent_id | 无 | default（PostgreSQL） | 设备目录 |
| 6 | device_category | 设备分类表 | id, name | 无 | default（PostgreSQL） | 设备目录 |
| 7 | equipment | 设备表 | id, code, category_id, location_id, status, repair_status | 无 | default（PostgreSQL） | 设备目录 |
| 8 | inspection_item | 巡检项目表 | id, equipment_id, name, standard, sort_order | 无 | default（PostgreSQL） | 设备目录 |
| 9 | inspection_plan | 巡检计划表 | id, name, frequency, weekdays, assignee_employee_no, active | 无 | default（PostgreSQL） | 巡检计划 |
| 10 | plan_equipment | 计划设备关联表 | id, plan_id, equipment_id | 无 | default（PostgreSQL） | 巡检计划 |
| 11 | inspection_task | 巡检任务表 | id, plan_id, equipment_id, execute_date, status | 无 | default（PostgreSQL） | 巡检计划 |
| 12 | task_item_snapshot | 任务项目快照表 | id, task_id, name, standard, sort_order | 无 | default（PostgreSQL） | 巡检计划 |
| 13 | schedule_failure | 计划生成失败表 | id, plan_id, equipment_id, execute_date, reason, resolved | 无 | default（PostgreSQL） | 巡检计划 |
| 14 | inspection_submission | 巡检提交表 | id, task_id, employee_no, submitted_at, verification_method | 无 | default（PostgreSQL） | 巡检提交 |
| 15 | inspection_submission_item | 巡检提交项表 | id, submission_id, outcome, decision, repair_ticket_no | 无 | default（PostgreSQL） | 巡检提交 |
| 16 | inspection_submission_photo | 巡检提交照片表 | id, task_id, submission_id, upload_id, object_key | 无 | default（PostgreSQL） | 巡检提交 |
| 17 | inspection_followup | 巡检异常跟进表 | id, item_id, decision, repair_ticket_no | 无 | default（PostgreSQL） | 巡检提交 |
| 18 | repair_order | 维修工单表 | id, ticket_no, equipment_id, status, technician_employee_no, version | 无 | default（PostgreSQL） | 维修管理 |
| 19 | repair_follower | 工单关注人表 | repair_id, employee_no | 无 | default（PostgreSQL） | 维修管理 |
| 20 | repair_update | 工单进展表 | id, repair_id, employee_no, description | 无 | default（PostgreSQL） | 维修管理 |
| 21 | repair_event | 工单事件表 | id, repair_id, event_type, detail | 无 | default（PostgreSQL） | 维修管理 |
| 22 | repair_work | 维修作业表 | id, repair_id, technician, cause, resolution, minutes | 无 | default（PostgreSQL） | 维修管理 |
| 23 | repair_work_photo | 维修作业照片表 | work_id, object_key | 无 | default（PostgreSQL） | 维修管理 |
| 24 | staged_work_photo | 暂存维修照片表 | id, repair_id, employee_no, upload_id, object_key, used | 无 | default（PostgreSQL） | 维修管理 |

## 2. 表字段详情

### 2.1 app_user（应用用户表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| employee_no | varchar(64) | 否 | - | 员工编号，唯一登录标识 | - |
| name | varchar(120) | 否 | - | 用户姓名 | - |
| password_hash | varchar(100) | 否 | - | 密码哈希 | - |
| enabled | boolean | 否 | true | 是否启用 | true:启用、false:停用 |
| must_change_password | boolean | 否 | true | 是否需修改密码 | true:需修改、false:已修改 |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| app_user_employee_no_key | 唯一索引 | employee_no | 员工编号唯一 |

### 2.2 app_user_role（用户角色关联表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| user_id | bigint | 否 | - | 用户ID，外键至 app_user.id | - |
| role | varchar(20) | 否 | - | 用户角色 | ADMIN:管理员、EMPLOYEE:员工、INSPECTOR:巡检员、TECHNICIAN:维修工 |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| app_user_role_pkey | 主键 | user_id, role | 复合主键 |

### 2.3 administrator_guard（管理员保护锁表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | integer | 否 | - | 固定锁标识，初始化为 1 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| administrator_guard_pkey | 主键 | id | 单行锁主键 |

### 2.4 account_audit（账号审计表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| employee_no | varchar(64) | 否 | - | 被操作账号 | - |
| actor | varchar(64) | 否 | - | 操作者账号 | - |
| action | varchar(40) | 否 | - | 操作类型 | HANDOVER:交接、DISABLE:停用、ROLES:调整角色 |
| reason | varchar(1000) | 否 | - | 操作原因 | - |
| created_at | timestamptz | 否 | - | 创建时间 | - |

**索引**：无显式二级索引。

### 2.5 facility_location（设施位置表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| name | varchar(120) | 否 | - | 位置名称 | - |
| parent_id | bigint | 是 | - | 上级位置ID，自关联 | - |

**索引**：无显式二级索引。

### 2.6 device_category（设备分类表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| name | varchar(100) | 否 | - | 分类名称，唯一 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| device_category_name_key | 唯一索引 | name | 分类名称唯一 |

### 2.7 equipment（设备表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| code | varchar(64) | 否 | - | 设备编码，唯一 | - |
| name | varchar(160) | 否 | - | 设备名称 | - |
| category_id | bigint | 否 | - | 分类ID，外键至 device_category.id | - |
| location_id | bigint | 否 | - | 位置ID，外键至 facility_location.id | - |
| status | varchar(20) | 否 | ENABLED | 设备状态 | ENABLED:启用、DISABLED:停用、ARCHIVED:归档 |
| repair_status | varchar(20) | 否 | NORMAL | 维修状态 | NORMAL:正常、FAULT:故障、REPAIRING:维修中、DISABLED:设备停用 |
| owner_employee_no | varchar(64) | 是 | - | 责任人员工编号 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| equipment_code_key | 唯一索引 | code | 设备编码唯一 |

### 2.8 inspection_item（巡检项目表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| equipment_id | bigint | 否 | - | 设备ID，外键至 equipment.id | - |
| name | varchar(160) | 否 | - | 检查项名称 | - |
| standard | varchar(500) | 否 | - | 检查标准 | - |
| sort_order | integer | 否 | 0 | 排序号 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| ix_inspection_item_equipment_order | 普通索引 | equipment_id, sort_order | 按设备读取检查项顺序 |

### 2.9 inspection_plan（巡检计划表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| name | varchar(120) | 否 | - | 计划名称 | - |
| frequency | varchar(10) | 否 | - | 执行频率 | DAILY:每日、WEEKLY:每周 |
| weekdays | varchar(20) | 否 | - | 每周执行日，ISO 星期值 1-7 | - |
| valid_from | date | 否 | - | 生效日期 | - |
| valid_to | date | 是 | - | 失效日期 | - |
| window_start | time | 否 | - | 执行窗口开始 | - |
| window_end | time | 否 | - | 执行窗口结束 | - |
| assignee_employee_no | varchar(64) | 否 | - | 负责人工号 | - |
| active | boolean | 否 | true | 是否启用 | true:启用、false:停用 |

**索引**：无显式二级索引。

### 2.10 plan_equipment（计划设备关联表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| plan_id | bigint | 否 | - | 计划ID，外键至 inspection_plan.id | - |
| equipment_id | bigint | 否 | - | 设备ID，外键至 equipment.id | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| uk_plan_equipment | 唯一索引 | plan_id, equipment_id | 同一计划中设备不重复 |

### 2.11 inspection_task（巡检任务表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| plan_id | bigint | 否 | - | 计划ID，外键至 inspection_plan.id | - |
| equipment_id | bigint | 否 | - | 设备ID，外键至 equipment.id | - |
| execute_date | date | 否 | - | 执行日期 | - |
| window_start | time | 否 | - | 执行窗口开始 | - |
| window_end | time | 否 | - | 执行窗口结束 | - |
| assignee_employee_no | varchar(64) | 否 | - | 执行人工号 | - |
| status | varchar(20) | 否 | PENDING | 任务状态 | PENDING:待执行、SYSTEM_DELAY:系统延迟、COMPLETED:已完成、CANCELLED:已取消 |
| system_delayed | boolean | 否 | false | 是否发生系统延迟 | true:是、false:否 |
| canceled_reason | varchar(500) | 是 | - | 取消原因 | - |
| canceled_by | varchar(64) | 是 | - | 取消操作人工号 | - |
| canceled_at | timestamptz | 是 | - | 取消时间 | - |
| completed_at | timestamptz | 是 | - | 完成时间 | - |
| was_missed | boolean | 否 | false | 是否漏检 | true:漏检、false:未漏检 |
| late_submission | boolean | 否 | false | 是否迟交 | true:迟交、false:未迟交 |
| late_reason | varchar(500) | 是 | - | 迟交原因 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| uk_task_plan_equipment_day | 唯一索引 | plan_id, equipment_id, execute_date | 同计划同设备同日唯一 |
| ix_inspection_task_assignee_date | 普通索引 | assignee_employee_no, execute_date | 按执行人和日期查询 |

### 2.12 task_item_snapshot（任务项目快照表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| task_id | bigint | 否 | - | 任务ID，外键至 inspection_task.id | - |
| name | varchar(160) | 否 | - | 项目名称快照 | - |
| standard | varchar(500) | 否 | - | 检查标准快照 | - |
| sort_order | integer | 否 | - | 排序号快照 | - |

**索引**：无显式二级索引。

### 2.13 schedule_failure（计划生成失败表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| plan_id | bigint | 否 | - | 计划ID，外键至 inspection_plan.id | - |
| equipment_id | bigint | 否 | - | 设备ID，外键至 equipment.id | - |
| execute_date | date | 否 | - | 预期执行日期 | - |
| reason | varchar(500) | 否 | - | 失败原因 | - |
| resolved | boolean | 否 | false | 是否已处理 | true:已处理、false:未处理 |
| created_at | timestamptz | 否 | CURRENT_TIMESTAMP | 创建时间 | - |

**索引**：无显式二级索引。

### 2.14 inspection_submission（巡检提交表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| task_id | bigint | 否 | - | 任务ID，唯一外键至 inspection_task.id | - |
| employee_no | varchar(64) | 否 | - | 提交人工号 | - |
| submitted_at | timestamptz | 否 | - | 提交时间 | - |
| verification_method | varchar(10) | 是 | - | 设备核对方式 | SCAN:扫码、MANUAL:手工输入 |
| manual_reason | varchar(500) | 是 | - | 手工输入原因 | - |
| client_submission_id | varchar(100) | 是 | - | 客户端幂等提交标识 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| inspection_submission_task_id_key | 唯一索引 | task_id | 一个任务一次正式提交 |
| ix_inspection_submission_employee_time | 普通索引 | employee_no, submitted_at DESC | 按员工查询提交历史 |
| ux_inspection_submission_idem | 部分唯一索引 | employee_no, client_submission_id | 客户端提交标识非空时幂等去重 |

### 2.15 inspection_submission_item（巡检提交项表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| submission_id | bigint | 否 | - | 提交ID，外键至 inspection_submission.id | - |
| task_item_snapshot_id | bigint | 否 | - | 任务项目快照ID，外键至 task_item_snapshot.id | - |
| name | varchar(160) | 否 | - | 项目名称 | - |
| standard | varchar(500) | 否 | - | 检查标准 | - |
| outcome | varchar(20) | 否 | - | 检查结果 | NORMAL:正常、ABNORMAL:异常 |
| description | varchar(1000) | 是 | - | 结果描述，异常时必填 | - |
| decision | varchar(20) | 是 | - | 异常处置 | DEFER:暂不报修、REPORT:报修、LINK:关联已有工单 |
| decision_reason | varchar(1000) | 是 | - | 暂不报修原因 | - |
| repair_ticket_no | varchar(40) | 是 | - | 关联或新建的维修单号 | - |

**索引**：无显式二级索引。

### 2.16 inspection_submission_photo（巡检提交照片表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| task_id | bigint | 否 | - | 任务ID，外键至 inspection_task.id | - |
| submission_id | bigint | 是 | - | 正式提交ID，外键至 inspection_submission.id | - |
| employee_no | varchar(64) | 否 | - | 上传人工号 | - |
| upload_id | varchar(100) | 否 | - | 客户端上传标识 | - |
| content_sha256 | varchar(64) | 否 | - | 图片内容哈希 | - |
| object_key | varchar(500) | 否 | - | 对象存储键 | - |
| used | boolean | 否 | false | 是否已用于正式提交 | true:已使用、false:未使用 |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| inspection_submission_photo_pkey | 主键 | id | 主键 |
| inspection_submission_photo_task_employee_upload_key | 唯一索引 | task_id, employee_no, upload_id | 同任务同人同上传标识唯一 |

### 2.17 inspection_followup（巡检异常跟进表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| item_id | bigint | 否 | - | 提交项ID，唯一外键至 inspection_submission_item.id | - |
| employee_no | varchar(64) | 否 | - | 跟进人工号 | - |
| decision | varchar(20) | 否 | - | 跟进决策 | REPORT:报修、LINK:关联已有工单 |
| repair_ticket_no | varchar(40) | 否 | - | 维修单号 | - |
| created_at | timestamptz | 否 | - | 创建时间 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| inspection_followup_item_id_key | 唯一索引 | item_id | 每个异常项只跟进一次 |

### 2.18 repair_order（维修工单表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| ticket_no | varchar(40) | 否 | - | 工单号，唯一 | - |
| equipment_id | bigint | 否 | - | 设备ID，外键至 equipment.id | - |
| reporter_employee_no | varchar(64) | 否 | - | 报修人工号 | - |
| description | varchar(2000) | 否 | - | 故障描述 | - |
| photo_key | varchar(500) | 是 | - | 故障照片对象键 | - |
| status | varchar(20) | 否 | NEW | 工单状态 | NEW:新建、ASSIGNED:已指派、IN_PROGRESS:处理中、PENDING_ACCEPTANCE:待验收、COMPLETED:已完成、CLOSED:已关闭 |
| created_at | timestamptz | 否 | - | 创建时间 | - |
| technician_employee_no | varchar(64) | 是 | - | 当前维修工工号 | - |
| version | bigint | 否 | 0 | 乐观锁版本号 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| repair_order_ticket_no_key | 唯一索引 | ticket_no | 工单号唯一 |
| ix_repair_reporter_created | 普通索引 | reporter_employee_no, created_at DESC | 按报修人查询工单 |

### 2.19 repair_follower（工单关注人表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| repair_id | bigint | 否 | - | 工单ID，外键至 repair_order.id | - |
| employee_no | varchar(64) | 否 | - | 关注人工号 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| repair_follower_pkey | 主键 | repair_id, employee_no | 复合主键 |

### 2.20 repair_update（工单进展表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| repair_id | bigint | 否 | - | 工单ID，外键至 repair_order.id | - |
| employee_no | varchar(64) | 否 | - | 更新人工号 | - |
| description | varchar(2000) | 否 | - | 进展内容 | - |
| created_at | timestamptz | 否 | - | 创建时间 | - |

**索引**：无显式二级索引。

### 2.21 repair_event（工单事件表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| repair_id | bigint | 否 | - | 工单ID，外键至 repair_order.id | - |
| employee_no | varchar(64) | 否 | - | 操作人工号 | - |
| event_type | varchar(30) | 否 | - | 事件类型 | ASSIGNED:指派、ACCEPTED:接单、REJECTED:退回、COMPLETED:完工、APPROVED:验收通过、APPROVED_ON_BEHALF:代验收通过、CLOSED:关闭 |
| detail | varchar(6500) | 否 | - | 事件详情 | - |
| created_at | timestamptz | 否 | - | 创建时间 | - |

**索引**：无显式二级索引。

### 2.22 repair_work（维修作业表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| repair_id | bigint | 否 | - | 工单ID，外键至 repair_order.id | - |
| technician | varchar(64) | 否 | - | 维修人工号 | - |
| cause | varchar(2000) | 否 | - | 故障原因 | - |
| resolution | varchar(2000) | 否 | - | 处理结果 | - |
| parts | varchar(2000) | 否 | - | 更换配件 | - |
| minutes | integer | 否 | - | 维修工时，必须大于 0 | - |
| completed_at | timestamptz | 否 | - | 完工时间 | - |

**索引**：无显式二级索引。

### 2.23 repair_work_photo（维修作业照片表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| work_id | bigint | 否 | - | 作业ID，外键至 repair_work.id | - |
| object_key | varchar(500) | 否 | - | 照片对象键 | - |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| repair_work_photo_pkey | 主键 | work_id, object_key | 复合主键 |

### 2.24 staged_work_photo（暂存维修照片表）

| 字段名 | 数据类型 | 允许为空 | 默认值 | 字段含义 | 枚举值说明 |
| :--- | :--- | :---: | :--- | :--- | :--- |
| id | bigint | 否 | identity | 主键ID | - |
| repair_id | bigint | 否 | - | 工单ID，外键至 repair_order.id | - |
| employee_no | varchar(64) | 否 | - | 上传人工号 | - |
| upload_id | varchar(100) | 否 | - | 客户端上传标识 | - |
| content_sha256 | varchar(64) | 否 | - | 图片内容哈希 | - |
| object_key | varchar(500) | 否 | - | 对象存储键 | - |
| used | boolean | 否 | false | 是否已并入维修作业 | true:已使用、false:未使用 |

**索引**

| 索引名 | 类型 | 字段 | 说明 |
| :--- | :--- | :--- | :--- |
| staged_work_photo_repair_employee_upload_key | 唯一索引 | repair_id, employee_no, upload_id | 同工单同人同上传标识唯一 |

---

## 3. 分库分表与数据源

- 分库分表：无；未发现 ShardingSphere 配置、分表注解或路由逻辑。
- 数据源：所有表均位于 Spring Boot 默认 PostgreSQL 数据源；未发现 `@DS` 或多 `DataSource Bean`。
- 数据库迁移：Flyway，迁移目录为 `backend/src/main/resources/db/migration/`。

---

*共计 24 张数据表*
