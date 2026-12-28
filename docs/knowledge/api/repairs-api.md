# 维修与统计 API 文档

> 协议：HTTP REST
> 基础路径：`/api/repairs`、`/api/admin/repairs`、`/api/admin/stats`
> 入口类：`RepairOrderController`、`RepairDispatchController`、`StatsController`
> 鉴权：所有接口均需登录；`/api/admin/**` 还要求 `ROLE_ADMIN`；维修流转接口另有工单参与人、技术员或报修人校验

---

## 接口列表

| 序号 | 路径 | 方法 | 功能 | 需要鉴权 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | /api/admin/stats | GET | 查询巡检维修统计 | 是（ROLE_ADMIN） |
| 2 | /api/repairs | POST | 创建报修（含照片） | 是 |
| 3 | /api/repairs | POST | 创建报修（无照片） | 是 |
| 4 | /api/repairs/open-summary | GET | 查询设备未结工单摘要 | 是 |
| 5 | /api/repairs/{ticketNo}/follow | POST | 关注工单 | 是 |
| 6 | /api/repairs/mine | GET | 查询我相关工单 | 是 |
| 7 | /api/repairs/{ticketNo}/updates | POST | 添加工单进展 | 是 |
| 8 | /api/repairs/{ticketNo}/updates | GET | 查询工单进展 | 是 |
| 9 | /api/repairs/{ticketNo}/photo | GET | 获取报修照片 | 是 |
| 10 | /api/repairs/{ticketNo} | GET | 查询工单详情 | 是 |
| 11 | /api/admin/repairs | GET | 查询全部维修工单 | 是（ROLE_ADMIN） |
| 12 | /api/repairs/assigned | GET | 查询分配给我的维修工单 | 是 |
| 13 | /api/admin/repairs/{ticket}/assign | POST | 分配或转派维修工 | 是（ROLE_ADMIN） |
| 14 | /api/repairs/{ticket}/accept | POST | 维修工接单 | 是 |
| 15 | /api/repairs/{ticket}/reject | POST | 报修人驳回验收 | 是 |
| 16 | /api/repairs/{ticket}/approve | POST | 报修人验收通过 | 是 |
| 17 | /api/admin/repairs/{ticket}/approve-on-behalf | POST | 管理员代验收 | 是（ROLE_ADMIN） |
| 18 | /api/admin/repairs/{ticket}/close | POST | 管理员关闭工单 | 是（ROLE_ADMIN） |
| 19 | /api/repairs/{ticket}/complete | POST | 提交维修完成（JSON） | 是 |
| 20 | /api/repairs/{ticket}/complete | POST | 提交维修完成（含照片） | 是 |
| 21 | /api/repairs/{ticket}/work-photos | POST | 暂存维修照片 | 是 |
| 22 | /api/repairs/{ticket}/events | GET | 查询工单事件 | 是 |
| 23 | /api/repairs/{ticket}/work | GET | 查询维修记录 | 是 |
| 24 | /api/repairs/{ticket}/work/{workId}/photos/{index} | GET | 获取维修照片 | 是 |

---

## GET /api/admin/stats — 查询巡检维修统计

**入口**：`StatsController.stats`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：按日期范围统计设备、巡检任务和维修工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Query | from | LocalDate（ISO） | 否 | 开始日期；缺省为当月第一天 |
| Query | to | LocalDate（ISO） | 否 | 结束日期；缺省为当天 |

### 响应（`StatsView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| equipmentTotal | Integer | 是 | 未归档设备总数 |
| normal | Integer | 是 | 正常设备数 |
| fault | Integer | 是 | 故障设备数 |
| repairing | Integer | 是 | 维修中设备数 |
| disabled | Integer | 是 | 停用设备数 |
| from | String | 是 | 实际统计开始日期 |
| to | String | 是 | 实际统计结束日期 |
| cutoff | String | 是 | 统计截止时间 |
| dueTasks | Integer | 是 | 到期待巡检任务数 |
| onTimeTasks | Integer | 是 | 按时完成任务数 |
| lateTasks | Integer | 是 | 逾期提交任务数 |
| missedTasks | Integer | 是 | 漏检任务数 |
| notSubmittedTasks | Integer | 是 | 未提交任务数 |
| completionRate | Double | 否 | 完成率（百分比） |
| onTimeRate | Double | 否 | 按时率（百分比） |
| missedRate | Double | 否 | 漏检率（百分比） |
| systemDelayedTasks | Integer | 是 | 系统延迟任务数 |
| overdueTasks | Integer | 是 | 逾期任务数 |
| completedRepairs | Integer | 是 | 完成维修数 |
| closedRepairs | Integer | 是 | 关闭维修数 |
| averageRepairHours | Double | 否 | 平均维修时长（小时） |
| newRepairs | Integer | 是 | 统计期内新增工单数 |
| overdueDetails | Array<TaskSummary> | 是 | 逾期任务明细 |
| missedDetails | Array<TaskSummary> | 是 | 漏检任务明细 |
| systemDelayDetails | Array<SystemDelaySummary> | 是 | 系统延迟任务明细 |
| pendingAcceptanceDetails | Array<RepairSummary> | 是 | 待验收工单明细 |
| newAssignmentDetails | Array<RepairSummary> | 是 | 新工单明细 |
| openRepairDetails | Array<RepairSummary> | 是 | 未结工单明细 |

**`TaskSummary` / `SystemDelaySummary` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 任务 ID |
| executeDate | String | 是 | 执行日期 |
| equipmentCode | String | 是 | 设备编号 |
| assignee | String | 是 | 巡检员工号 |
| status | String | 是 | 任务状态 |

**`RepairSummary` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| ticketNo | String | 是 | 工单号 |
| deviceCode | String | 是 | 设备编号 |
| status | String | 是 | 工单状态 |
| reporter | String | 是 | 报修人工号 |
| createdAt | OffsetDateTime | 是 | 创建时间 |

---

## POST /api/repairs — 创建报修（含照片）

**入口**：`RepairOrderController.create`
**鉴权**：需要登录
**描述**：创建带故障照片的报修工单；照片必须为 JPEG/PNG 且不超过 1 MB。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Form/Query | deviceCode | String | 是 | 设备编号，@NotBlank |
| Form/Query | description | String | 是 | 故障描述，@NotBlank，最大 2000 |
| Part | photo | Binary | 是 | 故障照片；JPEG/PNG，最大 1 MB |

请求 Content-Type：`multipart/form-data`。

### 响应（`RepairView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| ticketNo | String | 是 | 工单号 |
| deviceCode | String | 是 | 设备编号 |
| deviceName | String | 是 | 设备名称 |
| description | String | 是 | 故障描述 |
| status | String | 是 | 工单状态 |
| createdAt | OffsetDateTime | 是 | 创建时间 |
| relationship | String | 是 | 当前用户与工单关系：REPORTED/FOLLOWING |
| version | Long | 是 | 乐观锁版本 |

---

## POST /api/repairs — 创建报修（无照片）

**入口**：`RepairOrderController.createWithoutPhoto`
**鉴权**：需要登录
**描述**：创建无照片的报修工单。

### 请求参数

**请求体（`CreateRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| deviceCode | String | 是 | @NotBlank | 设备编号 |
| description | String | 是 | @NotBlank，最大 2000 | 故障描述 |

### 响应（`RepairView`）

字段同“创建报修（含照片）”。

---

## GET /api/repairs/open-summary — 查询设备未结工单摘要

**入口**：`RepairOrderController.openSummary`
**鉴权**：需要登录
**描述**：查询指定设备处于 NEW、ASSIGNED、IN_PROGRESS、PENDING_ACCEPTANCE 的工单摘要。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Query | deviceCode | String | 是 | 设备编号，@NotBlank |

### 响应（`Array<OpenSummary>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| ticketNo | String | 是 | 工单号 |
| description | String | 是 | 故障描述 |
| status | String | 是 | 工单状态 |

---

## POST /api/repairs/{ticketNo}/follow — 关注工单

**入口**：`RepairOrderController.follow`
**鉴权**：需要登录
**描述**：报修人保持 REPORTED 关系；其他用户加入关注者列表。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticketNo | String | 是 | 工单号 |

### 响应（`RepairView`）

字段同“创建报修（含照片）”。

---

## GET /api/repairs/mine — 查询我相关工单

**入口**：`RepairOrderController.mine`
**鉴权**：需要登录
**描述**：返回当前用户作为报修人或关注人的工单。

### 请求参数

无。

### 响应（`Array<RepairView>`）

字段同“创建报修（含照片）”。

---

## POST /api/repairs/{ticketNo}/updates — 添加工单进展

**入口**：`RepairOrderController.addUpdate`
**鉴权**：需要登录，且当前用户须为报修人或关注人
**描述**：向未结束工单添加进展说明。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticketNo | String | 是 | 工单号 |

**请求体（`UpdateRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| description | String | 是 | @NotBlank，最大 2000 | 进展内容 |

### 响应（`UpdateView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | 操作人工号 |
| description | String | 是 | 进展内容 |
| createdAt | OffsetDateTime | 是 | 创建时间 |

---

## GET /api/repairs/{ticketNo}/updates — 查询工单进展

**入口**：`RepairOrderController.listUpdates`
**鉴权**：需要登录，且当前用户须为报修人或关注人
**描述**：按时间升序返回工单进展。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticketNo | String | 是 | 工单号 |

### 响应（`Array<UpdateView>`）

字段同“添加工单进展”。

---

## GET /api/repairs/{ticketNo}/photo — 获取报修照片

**入口**：`RepairOrderController.photo`
**鉴权**：需要登录，且当前用户须为报修人或关注人
**描述**：返回工单原始故障照片二进制内容，禁止缓存。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticketNo | String | 是 | 工单号 |

### 响应

二进制图片；`Content-Type` 由对象存储返回，缓存策略为 no-store。

---

## GET /api/repairs/{ticketNo} — 查询工单详情

**入口**：`RepairOrderController.detail`
**鉴权**：需要登录，且当前用户须为报修人或关注人
**描述**：返回工单详情。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticketNo | String | 是 | 工单号 |

### 响应（`RepairView`）

字段同“创建报修（含照片）”。
---

## GET /api/admin/repairs — 查询全部维修工单

**入口**：`RepairDispatchController.all`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回全部维修工单。

### 请求参数

无。

### 响应（`Array<DispatchView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| ticketNo | String | 是 | 工单号 |
| deviceCode | String | 是 | 设备编号 |
| deviceName | String | 是 | 设备名称 |
| description | String | 是 | 故障描述 |
| status | String | 是 | 工单状态 |
| technician | String | 是 | 当前维修工工号 |
| version | Long | 是 | 乐观锁版本 |

---

## GET /api/repairs/assigned — 查询分配给我的维修工单

**入口**：`RepairDispatchController.assigned`
**鉴权**：需要登录
**描述**：按创建时间倒序返回当前技术员负责的工单。

### 请求参数

无。

### 响应（`Array<DispatchView>`）

字段同“查询全部维修工单”。

---

## POST /api/admin/repairs/{ticket}/assign — 分配或转派维修工

**入口**：`RepairDispatchController.assign`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：分配 NEW 工单或转派已有工单；非 NEW 状态转派时必须填写原因。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

**请求体（`AssignRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| technician | String | 是 | @NotBlank | 维修工工号 |
| version | Long | 是 | - | 当前工单版本 |
| reason | String | 否 | - | 转派原因；非 NEW 状态必填 |

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/repairs/{ticket}/accept — 维修工接单

**入口**：`RepairDispatchController.accept`
**鉴权**：需要登录，且当前用户必须是该工单技术员
**描述**：将 ASSIGNED 工单转为接单状态。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

**请求体（`VersionRequest`）**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| version | Long | 是 | 当前工单版本 |

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/repairs/{ticket}/reject — 报修人驳回验收

**入口**：`RepairDispatchController.reject`
**鉴权**：需要登录，且当前用户必须是报修人且未参与维修
**描述**：驳回 PENDING_ACCEPTANCE 工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

**请求体（`RejectRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| version | Long | 是 | @NotNull | 当前工单版本 |
| reason | String | 是 | @NotBlank，最大 2000 | 驳回原因 |

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/repairs/{ticket}/approve — 报修人验收通过

**入口**：`RepairDispatchController.approve`
**鉴权**：需要登录，且当前用户必须是报修人且未参与维修
**描述**：验收通过 PENDING_ACCEPTANCE 工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

**请求体（`VersionRequest`）**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| version | Long | 是 | 当前工单版本 |

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/admin/repairs/{ticket}/approve-on-behalf — 管理员代验收

**入口**：`RepairDispatchController.approveOnBehalf`
**鉴权**：需要 `ROLE_ADMIN`，且管理员不能是维修参与人或当前技术员
**描述**：代报修人验收 PENDING_ACCEPTANCE 工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

**请求体（`RejectRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| version | Long | 是 | @NotNull | 当前工单版本 |
| reason | String | 是 | @NotBlank，最大 2000 | 代验收原因 |

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/admin/repairs/{ticket}/close — 管理员关闭工单

**入口**：`RepairDispatchController.close`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：以重复单、误报或撤回原因关闭未结束工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

**请求体（`CloseRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| version | Long | 是 | @NotNull | 当前工单版本 |
| reason | String | 是 | @NotBlank，最大 2000 | 关闭原因 |
| category | String | 是 | @NotBlank | 关闭类型：DUPLICATE/FALSE_ALARM/WITHDRAWN |
| primaryTicket | String | 否 | - | DUPLICATE 时必填，且须为同设备主单 |

**`category` 枚举**

| 值 | 含义 |
| :--- | :--- |
| DUPLICATE | 重复单 |
| FALSE_ALARM | 误报 |
| WITHDRAWN | 撤回 |

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/repairs/{ticket}/complete — 提交维修完成（JSON）

**入口**：`RepairDispatchController.complete`
**鉴权**：需要登录，且当前用户必须是该工单技术员
**描述**：使用已暂存照片提交维修完成记录。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

**请求体（`CompleteRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| version | Long | 是 | @NotNull | 当前工单版本 |
| cause | String | 是 | @NotBlank，最大 2000 | 故障原因 |
| resolution | String | 是 | @NotBlank，最大 2000 | 处理措施 |
| parts | String | 是 | @NotBlank，最大 2000 | 更换配件 |
| minutes | Integer | 是 | @NotNull @Positive | 工时（分钟） |
| photoIds | Array<String> | 否 | - | 已暂存照片 uploadId，最多 3 张且不得重复 |

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/repairs/{ticket}/complete — 提交维修完成（含照片）

**入口**：`RepairDispatchController.completeWithPhotos`
**鉴权**：需要登录，且当前用户必须是该工单技术员
**描述**：在完成维修时直接上传照片。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |
| Form/Query | version | Long | 是 | 当前工单版本 |
| Form/Query | cause | String | 是 | 故障原因，非空且最大 2000 |
| Form/Query | resolution | String | 是 | 处理措施，非空且最大 2000 |
| Form/Query | parts | String | 是 | 更换配件，非空且最大 2000 |
| Form/Query | minutes | Integer | 是 | 工时，必须大于 0 |
| Part | photos | Binary | 是 | 照片列表，最多 3 张；JPEG/PNG，每张最大 1 MB |

请求 Content-Type：`multipart/form-data`。

### 响应（`DispatchView`）

字段同“查询全部维修工单”。

---

## POST /api/repairs/{ticket}/work-photos — 暂存维修照片

**入口**：`RepairDispatchController.stagePhoto`
**鉴权**：需要登录，且当前用户必须是该工单技术员，工单须为 IN_PROGRESS
**描述**：按 uploadId 幂等暂存照片，同一 uploadId 内容必须一致。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |
| Form/Query | uploadId | String | 是 | 照片标识，最大 100 |
| Part | photo | Binary | 是 | JPEG/PNG，最大 1 MB |

请求 Content-Type：`multipart/form-data`。

### 响应（`Map<String,String>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| uploadId | String | 是 | 已暂存照片标识 |

---

## GET /api/repairs/{ticket}/events — 查询工单事件

**入口**：`RepairDispatchController.events`
**鉴权**：需要登录；允许管理员、报修人、技术员或关注人访问
**描述**：按时间升序返回工单事件。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

### 响应（`Array<EventView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | 操作人工号 |
| eventType | String | 是 | 事件类型 |
| detail | String | 是 | 事件详情 |
| createdAt | OffsetDateTime | 是 | 发生时间 |

---

## GET /api/repairs/{ticket}/work — 查询维修记录

**入口**：`RepairDispatchController.work`
**鉴权**：需要登录；允许管理员、报修人、技术员或关注人访问
**描述**：按完成时间升序返回维修记录。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |

### 响应（`Array<WorkView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 维修记录 ID |
| technician | String | 是 | 维修工工号 |
| cause | String | 是 | 故障原因 |
| resolution | String | 是 | 处理措施 |
| parts | String | 是 | 更换配件 |
| minutes | Integer | 是 | 工时（分钟） |
| completedAt | OffsetDateTime | 是 | 完成时间 |
| photoCount | Integer | 是 | 照片数量 |

---

## GET /api/repairs/{ticket}/work/{workId}/photos/{index} — 获取维修照片

**入口**：`RepairDispatchController.photo`
**鉴权**：需要登录；允许管理员、报修人、技术员或关注人访问
**描述**：按索引返回维修记录中的照片。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | ticket | String | 是 | 工单号 |
| Path | workId | Long | 是 | 维修记录 ID |
| Path | index | Integer | 是 | 照片索引，从 0 开始 |

### 响应

二进制图片；`Content-Type` 由对象存储返回，缓存策略为 no-store。
