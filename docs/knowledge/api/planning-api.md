# 巡检计划与任务 API 文档

> 协议：HTTP REST
> 基础路径：`/api/admin`、`/api/tasks`、`/api/inspections`
> 入口类：`PlanningController`
> 鉴权：`/api/admin/**` 需要 `ROLE_ADMIN`；其余接口需要登录并通常按当前用户过滤

---

## 接口列表

| 序号 | 路径 | 方法 | 功能 | 需要鉴权 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | /api/admin/plans | GET | 查询巡检计划 | 是（ROLE_ADMIN） |
| 2 | /api/admin/plans | POST | 创建巡检计划 | 是（ROLE_ADMIN） |
| 3 | /api/admin/plans/{planId}/preview | GET | 预览计划任务 | 是（ROLE_ADMIN） |
| 4 | /api/admin/plans/{planId}/publish | POST | 补跑/发布计划任务 | 是（ROLE_ADMIN） |
| 5 | /api/admin/schedule-failures | GET | 查询调度失败 | 是（ROLE_ADMIN） |
| 6 | /api/admin/plans/{planId}/retry | POST | 重试调度失败 | 是（ROLE_ADMIN） |
| 7 | /api/admin/tasks | GET | 查询任务列表 | 是（ROLE_ADMIN） |
| 8 | /api/admin/plans/{planId}/pause | POST | 暂停计划 | 是（ROLE_ADMIN） |
| 9 | /api/admin/plans/{planId}/resume | POST | 恢复计划 | 是（ROLE_ADMIN） |
| 10 | /api/admin/plans/{planId} | PUT | 更新计划 | 是（ROLE_ADMIN） |
| 11 | /api/admin/tasks/{taskId}/cancel | POST | 取消任务 | 是（ROLE_ADMIN） |
| 12 | /api/admin/tasks/overdue | GET | 查询全部逾期任务 | 是（ROLE_ADMIN） |
| 13 | /api/tasks/mine/overdue | GET | 查询我的逾期任务 | 是 |
| 14 | /api/inspections/preload | GET | 预加载离线巡检数据 | 是 |
| 15 | /api/tasks/mine | GET | 查询我的任务 | 是 |

---

## GET /api/admin/plans — 查询巡检计划

**入口**：`PlanningController.listPlans`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回全部巡检计划。

### 请求参数

无。

### 响应（`Array<PlanView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 计划 ID |
| name | String | 是 | 计划名称 |
| frequency | String | 是 | 频率：DAILY/WEEKLY |
| assigneeEmployeeNo | String | 是 | 巡检员工号 |
| equipmentCount | Integer | 是 | 关联设备数 |
| active | Boolean | 是 | 是否启用 |

---

## POST /api/admin/plans — 创建巡检计划

**入口**：`PlanningController.create`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：创建每日或每周巡检计划，并绑定启用设备。

### 请求参数

**请求体（`CreatePlan`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | 是 | @NotBlank | 计划名称 |
| frequency | String | 是 | @NotBlank | DAILY 或 WEEKLY |
| weekdays | Array<Integer> | 是 | @NotEmpty，值 1-7 | 每周执行日；WEEKLY 必须至少选择一天 |
| validFrom | LocalDate | 是 | @NotNull | 生效日期 |
| validTo | LocalDate | 否 | - | 失效日期，不得早于生效日期 |
| windowStart | LocalTime | 是 | @NotNull | 巡检窗口开始 |
| windowEnd | LocalTime | 是 | @NotNull | 巡检窗口结束，须晚于开始 |
| assigneeEmployeeNo | String | 是 | @NotBlank | 巡检员工号，须启用且有 INSPECTOR 角色 |
| equipmentIds | Array<Long> | 是 | @NotEmpty | 设备 ID 列表；设备须启用且至少有一个检查项 |

### 响应（`PlanView`）

字段同“查询巡检计划”。

---

## GET /api/admin/plans/{planId}/preview — 预览计划任务

**入口**：`PlanningController.preview`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：预览未来最多 14 个任务并检测时间冲突。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | planId | Long | 是 | 计划 ID |

### 响应（`Preview`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| planId | Long | 是 | 计划 ID |
| nextTasks | Array<PlannedTask> | 是 | 预计生成任务 |
| taskCount | Integer | 是 | 预计任务数 |
| conflicts | Array<String> | 是 | 时间冲突描述 |

**`PlannedTask` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| executeDate | LocalDate | 是 | 执行日期 |
| equipmentCode | String | 是 | 设备编号 |
| assigneeEmployeeNo | String | 是 | 巡检员工号 |
| windowStart | LocalTime | 是 | 窗口开始 |
| windowEnd | LocalTime | 是 | 窗口结束 |

---

## POST /api/admin/plans/{planId}/publish — 补跑/发布计划任务

**入口**：`PlanningController.publish`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：在指定日期范围内生成缺失任务；失败项写入调度失败记录。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | planId | Long | 是 | 计划 ID |
| Query | fromDate | LocalDate | 否 | 起始日期；缺省从今天或计划生效日开始 |
| Query | throughDate | LocalDate | 否 | 截止日期；缺省为起始日后 13 天 |

### 响应（`PublishResult`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| planId | Long | 是 | 计划 ID |
| created | Integer | 是 | 新建任务数 |
| failures | Array<String> | 是 | 失败原因列表 |

---

## GET /api/admin/schedule-failures — 查询调度失败

**入口**：`PlanningController.listFailures`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回未解决的调度失败。

### 请求参数

无。

### 响应（`Array<FailureView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 失败记录 ID |
| planId | Long | 是 | 计划 ID |
| executeDate | LocalDate | 是 | 执行日期 |
| equipmentCode | String | 是 | 设备编号 |
| reason | String | 是 | 失败原因 |

---

## POST /api/admin/plans/{planId}/retry — 重试调度失败

**入口**：`PlanningController.retry`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：按日期重试未解决的调度失败。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | planId | Long | 是 | 计划 ID |
| Query | date | LocalDate | 是 | 调度日期 |

### 响应（`RetryResult`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| planId | Long | 是 | 计划 ID |
| date | LocalDate | 是 | 重试日期 |
| created | Integer | 是 | 新建任务数 |
| unresolvedFailures | Array<FailureView> | 是 | 仍未解决的失败，字段同“查询调度失败” |

---

## GET /api/admin/tasks — 查询任务列表

**入口**：`PlanningController.listTasks`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：按日期、巡检员、位置和状态筛选任务。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Query | date | LocalDate | 否 | 执行日期 |
| Query | employeeNo | String | 否 | 巡检员工号 |
| Query | location | String | 否 | 位置名称包含关键字 |
| Query | status | String | 否 | 任务状态 |

### 响应（`Array<TaskView>`）

见“任务视图字段”。
---

## POST /api/admin/plans/{planId}/pause — 暂停计划

**入口**：`PlanningController.pause`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：将计划设为非活跃。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | planId | Long | 是 | 计划 ID |

### 响应（`PlanView`）

字段同“查询巡检计划”。

---

## POST /api/admin/plans/{planId}/resume — 恢复计划

**入口**：`PlanningController.resume`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：将计划恢复为活跃。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | planId | Long | 是 | 计划 ID |

### 响应（`PlanView`）

字段同“查询巡检计划”。

---

## PUT /api/admin/plans/{planId} — 更新计划

**入口**：`PlanningController.update`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：更新计划的基础字段；未提供的字段由 record 默认保持为 null，源码将 null 传入实体更新方法。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | planId | Long | 是 | 计划 ID |

**请求体（`UpdatePlan`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | 否 | - | 新计划名称 |
| frequency | String | 否 | - | DAILY 或 WEEKLY |
| weekdays | Array<Integer> | 否 | - | 每周执行日，值 1-7，非空 |
| validFrom | LocalDate | 否 | - | 生效日期 |
| validTo | LocalDate | 否 | - | 失效日期 |
| windowStart | LocalTime | 否 | - | 窗口开始 |
| windowEnd | LocalTime | 否 | - | 窗口结束 |
| assigneeEmployeeNo | String | 否 | - | 新巡检员工号，须启用且有 INSPECTOR 角色 |

### 响应（`PlanView`）

字段同“查询巡检计划”。

---

## POST /api/admin/tasks/{taskId}/cancel — 取消任务

**入口**：`PlanningController.cancel`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：取消尚未开始且未超过截止时间的 PENDING 任务。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | taskId | Long | 是 | 任务 ID |

**请求体（`CancelTask`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| reason | String | 是 | @NotBlank，最大 500 | 取消原因 |

### 响应（`TaskView`）

见“任务视图字段”。

---

## GET /api/admin/tasks/overdue — 查询全部逾期任务

**入口**：`PlanningController.overdueForAdmin`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回当前已逾期的全部任务。

### 请求参数

无。

### 响应（`Array<TaskView>`）

见“任务视图字段”。

---

## GET /api/tasks/mine/overdue — 查询我的逾期任务

**入口**：`PlanningController.overdueMine`
**鉴权**：需要登录
**描述**：返回当前登录巡检员的逾期任务。

### 请求参数

无。

### 响应（`Array<TaskView>`）

见“任务视图字段”。

---

## GET /api/inspections/preload — 预加载离线巡检数据

**入口**：`PlanningController.preload`
**鉴权**：需要登录
**描述**：按日期返回当前用户任务、关联设备、检查项和未结工单，供离线预加载。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Query | date | LocalDate | 否 | 目标日期；缺省为当前业务日期 |

### 响应（`PreloadView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| tasks | Array<TaskView> | 是 | 当日任务及我的逾期任务 |
| devices | Array<PreloadDevice> | 是 | 关联设备 |
| repairs | Array<PreloadRepair> | 是 | 关联设备的未结工单 |
| fetchedAt | OffsetDateTime | 是 | 数据获取时间 |

**`PreloadDevice` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| code | String | 是 | 设备编号 |
| name | String | 是 | 设备名称 |
| category | String | 是 | 分类名称 |
| location | String | 是 | 位置名称 |
| status | String | 是 | 设备状态 |
| repairStatus | String | 是 | 维修状态 |
| inspectionItems | Array<PreloadItem> | 是 | 检查项 |

**`PreloadItem` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| name | String | 是 | 检查项名称 |
| standard | String | 是 | 检查标准 |
| sortOrder | Integer | 是 | 排序号 |

**`PreloadRepair` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| ticketNo | String | 是 | 工单号 |
| deviceCode | String | 是 | 设备编号 |
| description | String | 是 | 故障描述 |
| status | String | 是 | 工单状态 |

---

## GET /api/tasks/mine — 查询我的任务

**入口**：`PlanningController.mine`
**鉴权**：需要登录
**描述**：查询当前登录用户在指定日期的巡检任务。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Query | date | LocalDate | 否 | 执行日期；缺省为当前业务日期 |

### 响应（`Array<TaskView>`）

见“任务视图字段”。

---

## 任务视图字段（`TaskView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 任务 ID |
| executeDate | LocalDate | 是 | 执行日期 |
| windowStart | LocalTime | 是 | 窗口开始 |
| windowEnd | LocalTime | 是 | 窗口结束 |
| assigneeEmployeeNo | String | 是 | 巡检员工号 |
| equipmentCode | String | 是 | 设备编号 |
| equipmentName | String | 是 | 设备名称 |
| category | String | 是 | 分类名称 |
| location | String | 是 | 位置名称 |
| status | String | 是 | 任务状态 |
| systemDelayed | Boolean | 是 | 是否系统延迟 |
| overdue | Boolean | 是 | 是否逾期 |
| wasMissed | Boolean | 是 | 是否漏检 |
| lateSubmission | Boolean | 是 | 是否逾期提交 |
| lateReason | String | 否 | 逾期提交原因 |
| canceledReason | String | 否 | 取消原因 |
| canceledBy | String | 否 | 取消人工号 |
| items | Array<TaskItemView> | 是 | 任务检查项快照 |

**`TaskItemView` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 快照 ID |
| name | String | 是 | 检查项名称 |
| standard | String | 是 | 检查标准 |
| sortOrder | Integer | 是 | 排序号 |
