# ER 关系图

> 生成时间：2027-01-01  
> 说明：依据 Flyway 迁移中的实际外键绘制；没有数据库外键约束的业务关联不作为 ER 关系推断。

## 组织与设备台账

**包含表**：enterprise、department、custom_role、facility_location、facility_location_path、device_category、equipment、inspection_item、knowledge_article。

**关系说明**：企业拥有部门和自定义角色；设备属于设备类别与位置，设备检查项依附设备；知识文章可关联设备类别。位置闭包表记录位置祖先与后代标识，迁移未声明对 location 的 FK。

```mermaid
erDiagram
    enterprise ||--o{ department : enterprise_code
    enterprise ||--o{ custom_role : enterprise_code
    department ||--o{ department : parent_id
    facility_location ||--o{ facility_location : parent_id
    device_category ||--o{ equipment : category_id
    facility_location ||--o{ equipment : location_id
    equipment ||--o{ inspection_item : equipment_id
    device_category o|--o{ knowledge_article : category_id
```

## 巡检计划与记录

**包含表**：inspection_plan、plan_equipment、inspection_task、task_item_snapshot、schedule_failure、inspection_task_transfer、inspection_submission、inspection_submission_item、inspection_submission_photo、inspection_followup。

**关系说明**：计划与设备通过 plan_equipment 关联并生成任务；任务有快照、可选转派记录及至多一条提交；提交包含检查项与照片，检查项可有一条跟进记录。schedule_failure 指向计划和设备。

```mermaid
erDiagram
    inspection_plan ||--o{ plan_equipment : plan_id
    equipment ||--o{ plan_equipment : equipment_id
    inspection_plan ||--o{ inspection_task : plan_id
    equipment ||--o{ inspection_task : equipment_id
    inspection_plan ||--o{ schedule_failure : plan_id
    equipment ||--o{ schedule_failure : equipment_id
    inspection_task ||--o{ task_item_snapshot : task_id
    inspection_task ||--o| inspection_submission : task_id
    inspection_task ||--o{ inspection_task_transfer : task_id
    inspection_task ||--o{ inspection_submission_photo : task_id
    inspection_submission ||--o{ inspection_submission_item : submission_id
    task_item_snapshot ||--o{ inspection_submission_item : task_item_snapshot_id
    inspection_submission ||--o{ inspection_submission_photo : submission_id
    inspection_submission_item ||--o| inspection_followup : item_id
```

## 维修工单

**包含表**：repair_order、repair_follower、repair_update、repair_event、repair_work、repair_work_photo、repair_work_material、staged_work_photo。

**关系说明**：维修工单属于设备，并拥有关注者、更新、事件、维修工作和暂存照片；维修工作包含维修照片和材料明细。

```mermaid
erDiagram
    equipment ||--o{ repair_order : equipment_id
    repair_order ||--o{ repair_follower : repair_id
    repair_order ||--o{ repair_update : repair_id
    repair_order ||--o{ repair_event : repair_id
    repair_order ||--o{ repair_work : repair_id
    repair_order ||--o{ staged_work_photo : repair_id
    repair_work ||--o{ repair_work_photo : work_id
    repair_work ||--o{ repair_work_material : work_id
```

## 账号与角色

**包含表**：app_user、app_user_role、app_user_custom_role、custom_role、custom_role_permission、custom_role_department、custom_role_location、department、facility_location、enterprise、account_audit、administrator_guard、enterprise_api_credential。

**关系说明**：用户角色关联表和自定义角色授权表通过显式外键连接用户、角色、部门和位置；用户 enterprise_code、department_id 与 enterprise、department 的关系为迁移字段/逻辑关联，其中 department_id 有外键，enterprise_code 有外键。审计和守卫表未声明业务外键。

```mermaid
erDiagram
    app_user ||--o{ app_user_role : user_id
    app_user ||--o{ app_user_custom_role : user_id
    custom_role ||--o{ app_user_custom_role : role_id
    custom_role ||--o{ custom_role_permission : role_id
    custom_role ||--o{ custom_role_department : role_id
    department ||--o{ custom_role_department : department_id
    custom_role ||--o{ custom_role_location : role_id
    facility_location ||--o{ custom_role_location : location_id
    enterprise ||--o{ department : enterprise_code
    enterprise ||--o{ custom_role : enterprise_code
    department ||--o{ department : parent_id
```

## 通知、集成与订阅

**包含表**：message_subscription、notification_outbox、webhook_subscription、webhook_delivery、subscription_plan、billing_invoice、ai_usage_event、ai_vision_submission、operation_audit。

**关系说明**：webhook 投递由订阅拥有；账单引用订阅计划。通知、AI 用量和视觉记录按企业/员工字段隔离，但迁移没有在所有此类字段上建立外键，因此不绘制推断关系。

```mermaid
erDiagram
    webhook_subscription ||--o{ webhook_delivery : subscription_id
    subscription_plan ||--o{ billing_invoice : plan_code
```

## 跨模块关联

| 主表 | 关联表 | 关联字段 | 关系 | 含义 |
|---|---|---|---|---|
| equipment | inspection_task | inspection_task.equipment_id → equipment.id | 1:N | 设备被安排巡检 |
| equipment | repair_order | repair_order.equipment_id → equipment.id | 1:N | 设备关联报修工单 |
| inspection_submission_item | inspection_followup | inspection_followup.item_id → inspection_submission_item.id | 1:0..1 | 巡检异常后续处理 |

> 注：app_user_role 与 repair_follower/repair_work_photo 等若未声明 PK，其基数按迁移中 FK 所能证明的方向表示；ER 不补造约束。
