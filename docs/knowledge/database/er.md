# ER 关系图

> 生成时间：2026-12-27
> 说明：按业务模块分区展示，聚焦核心关联字段，省略纯审计字段（created_at / updated_at 等）

---

## 模块一：用户与权限

**包含表**：app_user、app_user_role、account_audit、administrator_guard

**关系说明**：
- `app_user` 1:N `app_user_role`：一个用户可拥有多个角色，角色通过复合主键去重。
- `account_audit` 以 `employee_no` 记录账号操作轨迹，不建立外键。
- `administrator_guard` 是单行保护锁，不参与业务外键关系。

```mermaid
erDiagram
    app_user ||--o{ app_user_role : "user_id"

    app_user {
        bigint id PK "主键"
        varchar(64) employee_no UK "员工编号"
        varchar(120) name "姓名"
        boolean enabled "启用状态"
        boolean must_change_password "需改密状态"
    }
    app_user_role {
        bigint user_id PK_FK "关联 app_user.id"
        varchar(20) role PK "ADMIN管理员、EMPLOYEE员工、INSPECTOR巡检员、TECHNICIAN维修工"
    }
    account_audit {
        bigint id PK "主键"
        varchar(64) employee_no "被操作账号"
        varchar(64) actor "操作者"
        varchar(40) action "HANDOVER交接、DISABLE停用、ROLES调整角色"
        varchar(1000) reason "操作原因"
    }
    administrator_guard {
        integer id PK "固定锁标识"
    }
```

---

## 模块二：设备目录

**包含表**：facility_location、device_category、equipment、inspection_item

**关系说明**：
- `facility_location` 自关联形成层级位置。
- `device_category` 1:N `equipment`：设备归属于一个分类。
- `facility_location` 1:N `equipment`：设备部署在一个位置。
- `equipment` 1:N `inspection_item`：每台设备可配置多个巡检项目。

```mermaid
erDiagram
    facility_location ||--o{ facility_location : "parent_id"
    device_category ||--o{ equipment : "category_id"
    facility_location ||--o{ equipment : "location_id"
    equipment ||--o{ inspection_item : "equipment_id"

    facility_location {
        bigint id PK "主键"
        varchar(120) name "位置名称"
        bigint parent_id FK "上级位置"
    }
    device_category {
        bigint id PK "主键"
        varchar(100) name UK "分类名称"
    }
    equipment {
        bigint id PK "主键"
        varchar(64) code UK "设备编码"
        varchar(160) name "设备名称"
        bigint category_id FK "分类"
        bigint location_id FK "位置"
        varchar(20) status "ENABLED启用、DISABLED停用、ARCHIVED归档"
        varchar(20) repair_status "NORMAL正常、FAULT故障、REPAIRING维修中、DISABLED停用"
        varchar(64) owner_employee_no "责任人工号"
    }
    inspection_item {
        bigint id PK "主键"
        bigint equipment_id FK "设备"
        varchar(160) name "检查项"
        varchar(500) standard "检查标准"
        integer sort_order "排序"
    }
```

---

## 模块三：巡检计划

**包含表**：inspection_plan、plan_equipment、inspection_task、task_item_snapshot、schedule_failure

**关系说明**：
- `inspection_plan` N:N `equipment`（通过 `plan_equipment`）：计划可覆盖多台设备，设备也可被多个计划复用。
- `inspection_plan` 1:N `inspection_task`：按计划和日期生成任务。
- `equipment` 1:N `inspection_task`：任务绑定具体设备。
- `inspection_task` 1:N `task_item_snapshot`：任务固化生成时的检查项快照。
- `inspection_plan` 1:N `schedule_failure`，`equipment` 1:N `schedule_failure`：记录特定计划设备组合的生成失败。

```mermaid
erDiagram
    inspection_plan ||--o{ plan_equipment : "plan_id"
    equipment ||--o{ plan_equipment : "equipment_id"
    inspection_plan ||--o{ inspection_task : "plan_id"
    equipment ||--o{ inspection_task : "equipment_id"
    inspection_task ||--o{ task_item_snapshot : "task_id"
    inspection_plan ||--o{ schedule_failure : "plan_id"
    equipment ||--o{ schedule_failure : "equipment_id"

    inspection_plan {
        bigint id PK "主键"
        varchar(120) name "计划名称"
        varchar(10) frequency "DAILY每日、WEEKLY每周"
        varchar(20) weekdays "ISO星期1-7"
        varchar(64) assignee_employee_no "负责人"
        boolean active "启用状态"
    }
    plan_equipment {
        bigint id PK "主键"
        bigint plan_id FK "计划"
        bigint equipment_id FK "设备"
    }
    inspection_task {
        bigint id PK "主键"
        bigint plan_id FK "计划"
        bigint equipment_id FK "设备"
        date execute_date "执行日期"
        varchar(20) status "PENDING待执行、SYSTEM_DELAY系统延迟、COMPLETED已完成、CANCELLED已取消"
        boolean system_delayed "系统延迟标记"
        boolean was_missed "漏检标记"
        boolean late_submission "迟交标记"
    }
    task_item_snapshot {
        bigint id PK "主键"
        bigint task_id FK "任务"
        varchar(160) name "项目快照"
        varchar(500) standard "标准快照"
        integer sort_order "排序快照"
    }
    schedule_failure {
        bigint id PK "主键"
        bigint plan_id FK "计划"
        bigint equipment_id FK "设备"
        date execute_date "预期日期"
        varchar(500) reason "失败原因"
        boolean resolved "处理状态"
    }
```

---

## 模块四：巡检提交

**包含表**：inspection_submission、inspection_submission_item、inspection_submission_photo、inspection_followup

**关系说明**：
- `inspection_task` 1:1 `inspection_submission`：一个任务仅允许一份正式提交。
- `inspection_submission` 1:N `inspection_submission_item`：提交包含多个检查项结果。
- `task_item_snapshot` 1:N `inspection_submission_item`：结果引用任务中的项目快照。
- `inspection_task` 1:N `inspection_submission_photo`，`inspection_submission` 1:N `inspection_submission_photo`：照片先暂存，正式提交后关联提交单。
- `inspection_submission_item` 1:1 `inspection_followup`：异常项最多跟进一次。

```mermaid
erDiagram
    inspection_task ||--|| inspection_submission : "task_id"
    inspection_submission ||--o{ inspection_submission_item : "submission_id"
    task_item_snapshot ||--o{ inspection_submission_item : "task_item_snapshot_id"
    inspection_task ||--o{ inspection_submission_photo : "task_id"
    inspection_submission ||--o{ inspection_submission_photo : "submission_id"
    inspection_submission_item ||--|| inspection_followup : "item_id"

    inspection_task {
        bigint id PK "任务"
    }
    inspection_submission {
        bigint id PK "主键"
        bigint task_id FK_UK "任务"
        varchar(64) employee_no "提交人"
        varchar(10) verification_method "SCAN扫码、MANUAL手工输入"
        varchar(100) client_submission_id "客户端幂等标识"
    }
    inspection_submission_item {
        bigint id PK "主键"
        bigint submission_id FK "提交单"
        bigint task_item_snapshot_id FK "项目快照"
        varchar(20) outcome "NORMAL正常、ABNORMAL异常"
        varchar(20) decision "DEFER暂不报修、REPORT报修、LINK关联工单"
        varchar(40) repair_ticket_no "维修单号"
    }
    inspection_submission_photo {
        bigint id PK "主键"
        bigint task_id FK "任务"
        bigint submission_id FK "正式提交"
        varchar(100) upload_id "上传标识"
        varchar(500) object_key "对象键"
        boolean used "是否已使用"
    }
    inspection_followup {
        bigint id PK "主键"
        bigint item_id FK_UK "提交项"
        varchar(20) decision "REPORT报修、LINK关联工单"
        varchar(40) repair_ticket_no "维修单号"
    }
```

---

## 模块五：维修管理

**包含表**：repair_order、repair_follower、repair_update、repair_event、repair_work、repair_work_photo、staged_work_photo

**关系说明**：
- `equipment` 1:N `repair_order`：设备可产生多张维修工单。
- `repair_order` 1:N `repair_follower`：报修人和关注人通过工单关联人员。
- `repair_order` 1:N `repair_update`：工单可有多次人工进展更新。
- `repair_order` 1:N `repair_event`：状态流转和关键动作形成事件流水。
- `repair_order` 1:N `repair_work`：验收相关作业记录。
- `repair_work` 1:N `repair_work_photo`：作业记录可包含多张照片。
- `repair_order` 1:N `staged_work_photo`：照片先暂存，完成作业时并入 `repair_work_photo`。

```mermaid
erDiagram
    equipment ||--o{ repair_order : "equipment_id"
    repair_order ||--o{ repair_follower : "repair_id"
    repair_order ||--o{ repair_update : "repair_id"
    repair_order ||--o{ repair_event : "repair_id"
    repair_order ||--o{ repair_work : "repair_id"
    repair_work ||--o{ repair_work_photo : "work_id"
    repair_order ||--o{ staged_work_photo : "repair_id"

    equipment {
        bigint id PK "设备"
    }
    repair_order {
        bigint id PK "主键"
        varchar(40) ticket_no UK "工单号"
        bigint equipment_id FK "设备"
        varchar(64) reporter_employee_no "报修人"
        varchar(20) status "NEW新建、ASSIGNED指派、IN_PROGRESS处理中、PENDING_ACCEPTANCE待验收、COMPLETED完成、CLOSED关闭"
        varchar(64) technician_employee_no "维修工"
        bigint version "乐观锁版本"
    }
    repair_follower {
        bigint repair_id PK_FK "工单"
        varchar(64) employee_no PK "关注人"
    }
    repair_update {
        bigint id PK "主键"
        bigint repair_id FK "工单"
        varchar(64) employee_no "更新人"
        varchar(2000) description "进展内容"
    }
    repair_event {
        bigint id PK "主键"
        bigint repair_id FK "工单"
        varchar(64) employee_no "操作人"
        varchar(30) event_type "ASSIGNED指派、ACCEPTED接单、REJECTED退回、COMPLETED完工、APPROVED验收、APPROVED_ON_BEHALF代验收、CLOSED关闭"
        varchar(6500) detail "事件详情"
    }
    repair_work {
        bigint id PK "主键"
        bigint repair_id FK "工单"
        varchar(64) technician "维修工"
        varchar(2000) cause "故障原因"
        varchar(2000) resolution "处理结果"
        integer minutes "工时"
    }
    repair_work_photo {
        bigint work_id PK_FK "作业"
        varchar(500) object_key PK "对象键"
    }
    staged_work_photo {
        bigint id PK "主键"
        bigint repair_id FK "工单"
        varchar(64) employee_no "上传人"
        varchar(100) upload_id "上传标识"
        varchar(500) object_key "对象键"
        boolean used "是否已使用"
    }
```

---

## 跨模块关联

**说明**：以下关系连接设备目录、巡检计划、巡检提交与维修管理四个业务边界。

| 主表 | 关联表 | 关联字段 | 关系 | 跨模块含义 |
| :--- | :--- | :--- | :--- | :--- |
| equipment | device_category | equipment.category_id → device_category.id | N:1 | 设备归属分类（巡检计划/维修 → 设备目录） |
| equipment | facility_location | equipment.location_id → facility_location.id | N:1 | 设备部署位置（巡检计划/维修 → 设备目录） |
| inspection_plan | equipment | plan_equipment.plan_id/equipment_id | N:N | 巡检计划覆盖设备（巡检计划 → 设备目录） |
| inspection_task | equipment | inspection_task.equipment_id → equipment.id | N:1 | 任务绑定设备（巡检计划 → 设备目录） |
| inspection_submission | inspection_task | inspection_submission.task_id → inspection_task.id | 1:1 | 正式提交对应任务（巡检提交 → 巡检计划） |
| inspection_submission_item | task_item_snapshot | inspection_submission_item.task_item_snapshot_id → task_item_snapshot.id | N:1 | 结果引用任务项目快照（巡检提交 → 巡检计划） |
| repair_order | equipment | repair_order.equipment_id → equipment.id | N:1 | 工单归属设备（维修管理 → 设备目录） |
| inspection_submission_item | repair_order | inspection_submission_item.repair_ticket_no → repair_order.ticket_no | N:1（逻辑关联） | 异常项报修或关联工单（巡检提交 → 维修管理） |
| inspection_followup | repair_order | inspection_followup.repair_ticket_no → repair_order.ticket_no | N:1（逻辑关联） | 异常跟进指向工单（巡检提交 → 维修管理） |
