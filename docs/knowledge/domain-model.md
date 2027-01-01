# 智巡云后端服务能力地图

> 生成时间：2027-01-01
> 依据：架构、API 清单、数据库模型与 ER 文档，以及后端业务入口、领域实体、Repository 和相关测试。R/W 标注按实际读写路径归纳。

---

## 1. 服务定位

| 项目 | 内容 |
| :--- | :--- |
| 服务职责 | 为园区设备巡检和维修提供从组织账号、设备台账、巡检计划与记录到维修工单的业务闭环。 |
| 系统角色 | 核心业务服务（模块化单体）；是否另有支撑域分类 <!-- TODO: 待确认 --> |
| 上游调用方 | 管理端、小程序及获授权的开放 API 客户端；开放 API 使用企业凭据与 scope。 |
| 下游业务依赖 | PostgreSQL 和 S3 兼容对象存储；可选微信订阅消息、Webhook 接收方及 AI 模型服务。没有发现内部业务微服务或消息队列。 |

## 2. 核心业务场景

| 场景 | 触发条件 | 业务目标 | 涉及数据（R/W） | 外部业务依赖 |
| :--- | :--- | :--- | :--- | :--- |
| **维护企业和巡检组织** | 管理员登录后创建账号、部门、地点和角色 | 让企业成员按职责和业务范围访问设备、巡检与维修能力 | `[R/W] enterprise`、`app_user`、`app_user_role`、`department`、`facility_location`、`custom_role` 及授权关联；`[W] account_audit` | 无 |
| **建立台账并制定巡检任务** | 管理员维护设备/检查项并配置计划；到期生成任务 | 固定设备检查标准、执行人和执行窗口，供巡检员执行 | `[R/W] equipment`、`device_category`、`facility_location`、`inspection_item`、`inspection_plan`、`plan_equipment`、`inspection_task`、`task_item_snapshot`；必要时 `[W] schedule_failure` | 无 |
| **执行并同步巡检** | 巡检员领取任务、记录检查结果并提交（可先离线） | 保存每项正常/异常结果与照片；异常由巡检员自行选择暂缓、报修或关联工单 | `[R] inspection_task`、`task_item_snapshot`、`equipment`、`repair_order`；`[W] inspection_submission`、`inspection_submission_item`、`inspection_submission_photo`、`inspection_task`，按选择读写 `repair_order`、`repair_follower` | 对象存储用于照片 |
| **受理并完成维修** | 巡检员创建报修，管理员派工，维修工接单和填写维修记录，报修人/管理员验收 | 管理工单责任人、处理记录、时限和最终结果 | `[R/W] repair_order`、`repair_follower`、`repair_event`；完成时 `[W] repair_work`、`repair_work_photo`、`repair_work_material`；照片暂存 `[W] staged_work_photo`；读 `[R] equipment`、`app_user` | 对象存储用于维修照片；可选微信通知/Webhook |
| **外部协同与经营辅助** | 管理员配置 webhook/订阅；用户查询知识、调用 AI 或查看用量 | 将工单进展通知外部系统，提供设备知识问答、视觉辅助、维修草稿和套餐用量查看 | `[R/W] webhook_subscription`、`webhook_delivery`、`message_subscription`、`notification_outbox`；`[R/W] knowledge_article`、`ai_vision_submission`、`ai_usage_event`、`subscription_plan`、`billing_invoice`、`operation_audit`；相关能力还读 `[R] equipment`、`repair_order` | HTTPS webhook、微信、配置的 AI 模型 |

## 3. 业务模块

### 3.1 账号、企业与组织

解决企业成员登录、账号生命周期、角色/部门/地点授权与企业试用/套餐管理问题。内置账号管理、企业管理员、巡检员、维修工、普通员工和平台角色；业务授权还支持自定义角色及权限。账号、企业、组织、角色关联是本模块主写数据，审计记录用于追踪管理操作。平台角色可访问平台路径；API 凭据仅用于开放 API。自定义角色对应哪些岗位由企业配置，不能固定映射：<!-- TODO: 待确认 -->

| 能力名称 | 业务说明 | 涉及数据表（R/W） | 外部业务依赖 |
| :--- | :--- | :--- | :--- |
| 登录与密码 | 校验企业、员工账号和密码，提供当前身份、改密和退出 | `[R/W] app_user`、`enterprise`；`[W] account_audit`（账号管理动作） | 无 |
| 账号与角色 | 创建/停用账号、重置密码、交接责任事项并分配角色 | `[R/W] app_user`、`app_user_role`、`app_user_custom_role`、`account_audit`；交接可写计划任务、设备所有人和维修工单事件 | 无 |
| 企业组织与授权 | 维护部门、位置、自定义角色及权限/数据范围 | `[R/W] enterprise`、`department`、`facility_location`、`custom_role`、`custom_role_permission`、`custom_role_department`、`custom_role_location` | 无 |
| API 凭据与审计 | 管理开放 API 凭据及 scope，查询管理操作记录 | `[R/W] enterprise_api_credential`；`[R] operation_audit` | 开放 API 客户端 |
| 试用与套餐账单 | 注册试用企业、读取套餐/用量并记录模拟账单状态 | `[R/W] enterprise`、`billing_invoice`；`[R] subscription_plan`、`ai_usage_event` | 计费为模拟结算，真实支付依赖 <!-- TODO: 待确认 --> |

### 3.2 设备台账与知识

解决“巡检对象是什么、在哪里、按什么标准检查”的问题。管理员维护企业设备、类别、地点和检查项；员工可按设备编号查询可巡检信息。知识文章按设备类别和类型维护，供知识检索/AI 问答使用。设备停用、类别/地点企业范围和设备编码唯一性会限制后续操作。

| 能力名称 | 业务说明 | 涉及数据表（R/W） | 外部业务依赖 |
| :--- | :--- | :--- | :--- |
| 设备与位置维护 | 建立设备分类、位置层级、设备状态和附件 | `[R/W] device_category`、`facility_location`、`equipment`、`equipment_status_event`、`equipment_attachment`；位置范围另涉及 `facility_location_path` | 对象存储（附件） |
| 检查标准 | 为设备维护有序检查项 | `[R/W] inspection_item`；`[R] equipment` | 无 |
| 设备查询与统计 | 按设备编号查启用设备和检查项，汇总设备/维修情况 | `[R] equipment`、`device_category`、`facility_location`、`inspection_item`、`repair_order` | 无 |
| 知识维护与检索 | 维护故障案例、手册、FAQ 并检索有效文章 | `[R/W] knowledge_article`；`[R] device_category` | AI 问答能力可选调用模型 |

### 3.3 巡检计划与任务

解决按周期把设备分配给巡检员并形成可执行任务的问题。计划与设备关联后生成任务，任务保存当时检查标准快照，避免后续台账变化改写既有任务。管理员可管理任务、转派与取消；调度对生成失败留痕。计划生成的完整补偿/人工处理约定 <!-- TODO: 待确认 -->。

| 能力名称 | 业务说明 | 涉及数据表（R/W） | 外部业务依赖 |
| :--- | :--- | :--- | :--- |
| 计划配置 | 配置执行周期、窗口、执行人及设备 | `[R/W] inspection_plan`、`plan_equipment`；`[R] equipment`、`inspection_item`、`app_user` | 无 |
| 任务生成与调度 | 按计划创建每日任务和检查项快照，记录生成失败 | `[R/W] inspection_task`、`task_item_snapshot`、`schedule_failure`；`[R] inspection_plan`、`plan_equipment`、`equipment`、`inspection_item` | 无 |
| 任务查询、转派与取消 | 查看本人/管理范围任务并调整责任人或取消任务 | `[R/W] inspection_task`、`inspection_task_transfer`；`[R] inspection_submission`、`app_user` | 无 |

### 3.4 巡检记录与异常决策

解决巡检现场逐项留存结果、支持离线后重试同步，并由巡检员决定异常后续处理的问题。提交要求核对设备、完成全部任务检查项；同一员工和客户端提交标识重复送达时返回既有提交，不能将一个标识用于另一任务。异常结果必须选择暂缓、报修或关联；异常本身不会自动创建工单。暂缓项可由原提交人后续报修或关联工单。照片和提交数据随业务事务关联。

| 能力名称 | 业务说明 | 涉及数据表（R/W） | 外部业务依赖 |
| :--- | :--- | :--- | :--- |
| 离线提交与幂等同步 | 保存巡检逐项结果，识别重复提交并完成任务 | `[R] inspection_task`、`task_item_snapshot`、`equipment`、`repair_order`；`[R/W] inspection_submission`、`inspection_submission_item`、`inspection_submission_photo`、`inspection_task` | 对象存储（照片） |
| 异常跟进 | 查看暂缓异常并由提交人决定后续报修或关联有效工单 | `[R/W] inspection_followup`、`repair_order`；关联时可能 `[W] repair_follower` | 无 |
| 巡检历史 | 按设备查看有权限的巡检记录 | `[R] inspection_submission`、`inspection_submission_item`、`equipment` | 无 |

### 3.5 维修工单

解决从设备异常到维修分派、处理、验收和评价的闭环。工单可由巡检员显式报修或异常跟进创建；管理员派工，维修工接单后处理并提交工时、原因、措施、材料和照片；报修人验收或拒绝，管理员可在符合条件时代验。工单通过版本校验避免并发更新覆盖，并记录业务事件。有效状态路径见第 7 节。

| 能力名称 | 业务说明 | 涉及数据表（R/W） | 外部业务依赖 |
| :--- | :--- | :--- | :--- |
| 报修与关注 | 创建/查询工单，关联关注人 | `[R/W] repair_order`、`repair_follower`；`[R] equipment` | 无 |
| 派工与服务时限 | 设置维修人员、优先级、响应/完成时限，转派时记录原因 | `[R/W] repair_order`、`repair_event`；`[R] app_user` | 无 |
| 维修处理 | 接单、完成维修并保存材料及照片 | `[R/W] repair_order`、`repair_event`、`repair_work`、`repair_work_material`、`repair_work_photo`、`staged_work_photo` | 对象存储（照片） |
| 验收、关闭与评价 | 报修人验收/拒绝、管理员代验或关闭、报修人评价完成单 | `[R/W] repair_order`、`repair_event`；评价只允许完成后一次 | 无 |
| 工单查询与报表 | 按身份和范围查看工单、维修工作、事件和统计 | `[R] repair_order`、`repair_event`、`repair_work`、`repair_work_material`、`repair_work_photo`、`equipment` | 无 |

### 3.6 通知、Webhook 与 AI

解决业务进展对内通知、对外系统同步和辅助决策问题。工单事件可匹配企业启用的 webhook 订阅并进入投递队列；定时投递成功后标记送达，失败按递增间隔重试，达到次数后进入失败状态，可人工重试。微信通知只处理已同意的订阅；发送后撤销对应事件同意。AI 知识问答、故障诊断、维修草稿和图像识别是辅助结果，视觉结果需人工审核；具体模型可用性和业务决策权归属 <!-- TODO: 待确认 -->。

| 能力名称 | 业务说明 | 涉及数据表（R/W） | 外部业务依赖 |
| :--- | :--- | :--- | :--- |
| Webhook 订阅及投递 | 订阅工单业务事件并向 HTTPS 目标发送，记录投递和重试 | `[R/W] webhook_subscription`、`webhook_delivery`；事件来源 `[R] repair_order`、`repair_event` | 外部 HTTPS 接收方 |
| 微信通知 | 管理消息同意并发送维修事件/时限通知 | `[R/W] message_subscription`、`notification_outbox`；`[R] app_user`、`enterprise`、`repair_order` | 微信订阅消息 |
| AI 知识与维修辅助 | 结合知识文章回答问题、生成故障分析或维修记录草稿 | `[R] knowledge_article`、`equipment`、`repair_order`；用量 `[W] ai_usage_event` | AI 模型服务 |
| AI 视觉识别与复核 | 保存图片识别结果，由用户提交审核结论 | `[R/W] ai_vision_submission`、`ai_usage_event` | AI 模型服务、对象存储 |

## 4. 领域对象模型

### 4.1 核心领域对象

| 领域对象 | 业务含义 | 生命周期 | 归属服务 |
| :--- | :--- | :--- | :--- |
| 企业与成员 | 业务数据隔离边界和参与巡检/维修的员工身份 | 注册/启用 → 使用 → 停用；企业试用周期独立管理 | 本服务 owns |
| 设备及检查标准 | 需要维护和巡检的园区资产，以及每台设备的检查要求 | 建档 → 启用/停用；标准可维护 | 本服务 owns |
| 巡检计划 | 设备集合、周期、时间窗和执行人的安排 | 创建/调整 → 生效 → 停用 <!-- TODO: 状态枚举未确认 --> | 本服务 owns |
| 巡检任务 | 计划产生的单次设备检查工作及检查标准快照 | 待执行/系统延迟 → 完成或取消；可记录逾期提交 | 本服务 owns |
| 巡检提交与异常项 | 某员工对任务检查结果的凭证；异常项带独立处置选择 | 创建 → 记录检查项 → 异常暂缓/报修/关联及可选跟进 | 本服务 owns |
| 维修工单 | 某设备的一项报修、派工、维修处理和验收记录 | 新建 → 派工 → 处理中 → 待验收 → 完成，或关闭 | 本服务 owns |
| 维修工作记录 | 一次维修执行的原因、措施、材料、工时和照片 | 维修完成时写入 | 本服务 owns |
| 知识文章 / AI 识别记录 | 供检索的故障案例/手册/FAQ；图像识别并等待人工复核 | 文章启用/停用；识别待复核/已复核（更多状态含义 <!-- TODO: 待确认 -->） | 本服务 owns |
| Webhook 投递 / 通知待发项 | 记录业务事件对外或对员工的送达状态 | 待发送 → 已送达/最终失败；失败可重试 | 本服务 owns |

### 4.2 实体关系图

```mermaid
erDiagram
    企业 ||--o{ 部门 : 包含
    部门 ||--o{ 部门 : 上级
    设备类别 ||--o{ 设备 : 分类
    位置 ||--o{ 设备 : 安置
    设备 ||--o{ 检查项 : 定义
    巡检计划 ||--o{ 计划设备 : 安排
    设备 ||--o{ 计划设备 : 被安排
    巡检计划 ||--o{ 巡检任务 : 生成
    设备 ||--o{ 巡检任务 : 被检查
    巡检任务 ||--o{ 检查项快照 : 固化标准
    巡检任务 ||--o| 巡检提交 : 提交
    巡检提交 ||--o{ 巡检异常项 : 记录
    巡检异常项 ||--o| 异常跟进 : 后续处置
    设备 ||--o{ 维修工单 : 报修
    维修工单 ||--o{ 维修事件 : 留痕
    维修工单 ||--o{ 维修工作 : 处理
    维修工作 ||--o{ 维修材料 : 使用
    Webhook订阅 ||--o{ Webhook投递 : 接收
```

> 员工号与企业代码在多处作为业务关联字段，但不将未声明外键的关系画成实体约束。通知 outbox 与微信消息订阅按企业/员工/事件关联；AI 用量按企业/员工记录。

## 5. 数据归属边界

| 数据表（组） | 归属类型 | 业务含义 | 涉及业务场景 |
| :--- | :--- | :--- | :--- |
| `enterprise`, `app_user`, `app_user_role`, `department`, `custom_role*`, `app_user_custom_role` | 主写 | 企业、员工及授权配置 | 组织管理、认证 |
| `account_audit`, `administrator_guard` | 主写/读取 | 账号操作留痕与管理员保护配置；守卫表业务含义 <!-- TODO: 待确认 --> | 账号管理 |
| `facility_location`, `facility_location_path`, `device_category`, `equipment`, `inspection_item`, `equipment_status_event`, `equipment_attachment` | 主写 | 设备及巡检基础资料 | 台账、巡检 |
| `inspection_plan`, `plan_equipment`, `inspection_task`, `task_item_snapshot`, `schedule_failure`, `inspection_task_transfer` | 主写 | 巡检安排、任务和调度结果 | 计划与任务 |
| `inspection_submission`, `inspection_submission_item`, `inspection_submission_photo`, `inspection_followup` | 主写 | 巡检凭证、逐项结果及异常跟进 | 巡检 |
| `repair_order`, `repair_follower`, `repair_update`, `repair_event`, `repair_work`, `repair_work_photo`, `repair_work_material`, `staged_work_photo` | 主写 | 工单生命周期及处理凭证 | 维修 |
| `knowledge_article` | 主写 | 企业知识资料 | 知识检索、AI |
| `message_subscription`, `notification_outbox`, `webhook_subscription`, `webhook_delivery` | 主写 | 通知偏好、待发和投递记录 | 通知与集成 |
| `enterprise_api_credential`, `operation_audit` | 主写 | API 凭据与请求审计 | 开放 API、审计 |
| `subscription_plan`, `billing_invoice`, `ai_usage_event`, `ai_vision_submission` | 主写为主 | 套餐、模拟账单、AI 用量与视觉审核 | 订阅及 AI |
| `staged_work_photo`, `equipment_attachment`, 巡检/维修照片对象 | 数据库记录主写；对象内容在对象存储写入 | 业务附件元数据和对象键 | 台账、巡检、维修 |

> 上述表均由当前服务的 Repository/JdbcTemplate 读写路径管理；没有识别出仅 SELECT 的外部同步业务表。对象存储中的二进制文件不属于 PostgreSQL 表。

## 6. 事件流

没有发现 Kafka/RabbitMQ 等消息中间件。业务变更会写工单事件和持久化投递记录，再由进程内调度器处理。

| 方向 | 业务事件 | 触发条件 | 业务目标 |
| :--- | :--- | :--- | :--- |
| 发布/投递 | 工单创建、派工、接单、完成、验收、拒绝、关闭、评价、服务时限变更 | 对应工单动作成功，且匹配启用的订阅 | 通知企业 webhook 接收方；失败按计划重试，最终失败可手工重试 |
| 发布/投递 | 维修响应或完成超时 | 工单超过配置时限且仍处于对应未结束状态 | 向报修人、维修工及管理员创建微信通知待发项；event key 去重 |
| 消费 | 微信订阅消息发送结果 | 存在有效同意、用户微信身份和待发项 | 标记已发送或保留待重试状态；成功发送后取消该事件类型同意 |
| 消费 | Webhook HTTP 投递结果 | 到期投递被领取并发送 | 成功记为已投递；失败重试，最多五次后标记失败 |

## 7. 核心状态机

### 7.1 巡检任务

```mermaid
stateDiagram-v2
    [*] --> 待执行: 计划生成任务
    待执行 --> 系统延迟: 调度未能正常生成或补跑标记延迟
    待执行 --> 已完成: 巡检员提交全部检查结果
    系统延迟 --> 已完成: 巡检员完成允许提交的任务
    待执行 --> 已取消: 管理员取消任务
    系统延迟 --> 已取消: 管理员取消任务
```

提交发生在执行时间窗之前会被拒绝；超过窗口需填写逾期原因。具体“系统延迟”产生场景以调度实现为准，部分故障恢复流程 <!-- TODO: 待确认 -->。

### 7.2 维修工单

```mermaid
stateDiagram-v2
    [*] --> 新建: 巡检员选择报修
    新建 --> 已派工: 管理员分配维修工
    已派工 --> 处理中: 维修工接单
    已派工 --> 已关闭: 管理员关闭
    处理中 --> 待验收: 维修工提交处理记录
    待验收 --> 处理中: 报修人拒绝验收
    待验收 --> 已完成: 报修人验收或管理员代验
    新建 --> 已关闭: 管理员关闭
    处理中 --> 已关闭: 管理员关闭
    待验收 --> 已关闭: 管理员关闭
```

## 8. 业务规则与约束

| 规则编号 | 规则描述 | 涉及实体 | 违反后果 |
| :--- | :--- | :--- | :--- |
| BR-01 | 巡检提交人必须是任务当前执行人；设备编号必须与任务设备一致，且设备启用。 | 巡检任务、设备 | 拒绝提交 |
| BR-02 | 必须为任务内全部检查项各提交一次结果；异常需有描述和处置选择。暂缓需说明原因，报修需选分组，关联需指定同设备未结束工单。 | 巡检提交、异常项、工单 | 拒绝提交 |
| BR-03 | 异常记录不会自动报修；只有选择报修才创建工单，选择关联则连接有效工单。 | 异常项、工单 | 需由巡检员明确决策 |
| BR-04 | 同一员工的客户端提交标识重试返回既有提交；该标识若已被不同任务使用则冲突。任务本身至多一条巡检提交。 | 巡检提交 | 返回既有结果或拒绝冲突提交 |
| BR-05 | 离线同步若准备新建报修而设备出现仍未结束的工单，须确认另建或改为关联。 | 巡检提交、工单 | 拒绝同步并要求处理冲突 |
| BR-06 | 巡检可在执行窗口结束后补交，但必须填写逾期原因。 | 巡检任务、提交 | 拒绝缺少原因的提交 |
| BR-07 | 维修操作必须使用当前工单版本；派工需选择启用的维修工；非首次转派要填写原因。 | 工单、员工 | 拒绝过期更新/无效维修工 |
| BR-08 | 只有指定维修工可接单和提交维修记录；仅处理中工单可完成。 | 工单、维修工作 | 拒绝未授权或状态不符操作 |
| BR-09 | 报修人仅可验收本人报修且未参与维修的待验收工单；管理员代验时不得是维修参与人或指定维修工。 | 工单、维修事件 | 拒绝越权验收 |
| BR-10 | 已完成工单只能评价一次；关闭类别限定为重复、误报或撤回，重复单须指向同设备主单。 | 工单 | 拒绝无效操作 |
| BR-11 | Webhook 地址必须是 HTTPS；订阅事件必须属于支持集合。投递失败最多自动尝试五次，最终失败项可人工重试。 | Webhook 订阅、投递 | 拒绝非法订阅或记录失败 |
| BR-12 | AI 视觉请求按请求标识去重且需审核结论；图片与业务数据按企业/员工权限读取。审核状态完整枚举含义 <!-- TODO: 待确认 --> | AI 视觉记录 | 拒绝不合法复核/越权读取 |

## 9. 角色与权限边界

| 角色/身份 | 可触发能力（代码中可确认） | 限制 |
| :--- | :--- | :--- |
| 企业管理员（ADMIN） | 账号组织、设备/计划管理、维修派工/关闭、管理审计、订阅和管理接口 | 管理范围受企业隔离；代验不可由维修参与人执行 |
| 巡检员（INSPECTOR） | 查看设备、执行本人任务、提交巡检、查看本人设备巡检记录 | 不能提交他人任务；接口还受企业自定义权限/范围影响 |
| 维修工（TECHNICIAN） | 查看分派工单、接单、填写维修工作 | 只能操作分派给自己的工单 |
| 普通员工（EMPLOYEE） | 读取/操作维修相关能力；作为报修人可跟踪自己的工单并验收 | 具体普通员工在各维修端点的可见范围依端点关系校验；<!-- TODO: 待确认 --> |
| 平台管理员（PLATFORM） | 平台管理路径 | 只能访问平台路径及退出 |
| 开放 API 凭据 | `/api/open/` 中 credential scope 授权的开放读取能力 | 每个请求需有效且未撤销凭据，scope 与企业范围匹配 |
| 自定义角色 | 管理员配置的业务权限和部门/地点范围 | 自定义角色与岗位的标准对应关系 <!-- TODO: 待确认 --> |

## 10. 关键异常场景

| 场景 | 异常条件 | 已确认兜底策略 | 是否需要人工介入 |
| :--- | :--- | :--- | :--- |
| 离线提交重放 | 同一客户端提交标识重复到达 | 返回已经保存的提交；任务锁和唯一约束阻止重复提交 | 否 |
| 离线期间已有新工单 | 同步选择新建工单，但该设备已有未结束工单 | 返回冲突，要求巡检员关联既有工单或确认另建 | 需要巡检员决策 |
| 并发更新维修单 | 工单版本已变化 | 返回冲突并要求刷新后重试 | 需要操作者重试 |
| Webhook 目标失败 | 非 2xx 或发送抛错 | 按 1、5、15、60 分钟间隔重试；第五次失败进入 FAILED，可人工触发重试 | 最终失败需管理员决定是否重试 |
| 订阅消息发送失败 | 微信调用失败 | 通知记录保留错误并进入重试调度；达到上限后的最终处置 <!-- TODO: 待确认 --> | <!-- TODO: 待确认 --> |
| 计划任务生成异常 | 计划/设备无法生成任务 | 写入 schedule_failure，存在管理查询/处理入口；自动修复完整策略 <!-- TODO: 待确认 --> | <!-- TODO: 待确认 --> |
| AI 不可用或无生成结果 | 模型未配置、失败或未生成 | AI 接口提供 generated/message 类结果；业务降级含义 <!-- TODO: 待确认 --> | <!-- TODO: 待确认 --> |

---

*共计 6 个业务模块，5 个核心场景，47 张数据库表（均由本服务管理），3 类外部业务依赖：对象存储、AI 模型服务及通知/集成接收方。*
