# 巡检提交与异常处置 API 文档

> 协议：HTTP REST
> 基础路径：`/api/tasks`、`/api/inspections`、`/api/equipment`
> 入口类：`InspectionSubmissionController`
> 鉴权：所有接口需要登录；多数接口进一步校验任务/提交归属，历史接口要求 ADMIN 或 INSPECTOR 角色

---

## 接口列表

| 序号 | 路径 | 方法 | 功能 | 需要鉴权 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | /api/tasks/{taskId}/submit | POST | 提交巡检结果 | 是 |
| 2 | /api/tasks/{taskId}/photos | POST | 暂存巡检照片 | 是 |
| 3 | /api/inspections/submissions/{submissionId}/photos/{index} | GET | 获取巡检照片 | 是 |
| 4 | /api/equipment/{code}/history | GET | 查询设备巡检历史 | 是（ADMIN 或 INSPECTOR） |
| 5 | /api/admin/inspections/deferred | GET | 查询全部暂不报修项 | 是（ROLE_ADMIN） |
| 6 | /api/inspections/mine/deferred | GET | 查询我的暂不报修项 | 是 |
| 7 | /api/inspections/items/{itemId}/follow-up | POST | 后续报修或关联工单 | 是 |

---

## POST /api/tasks/{taskId}/submit — 提交巡检结果

**入口**：`InspectionSubmissionController.submit`
**鉴权**：需要登录，且只能提交分配给本人的任务
**描述**：提交全部检查项结果、设备核对信息和异常处置；支持离线同步幂等回执。异常记录本身不会自动创建报修，只有明确选择 REPORT 才创建工单，或选择 LINK 关联已有工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | taskId | Long | 是 | 巡检任务 ID |

**请求体（`SubmitInspection`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| items | Array<ResultItemInput> | 是 | @NotEmpty，元素须通过 @Valid | 全部检查项结果 |
| lateReason | String | 否 | 最大 500 | 逾期补交原因；逾期时必填 |
| verifiedDeviceCode | String | 是 | 最大 64 | 核对的设备编号，必须与任务设备一致 |
| verificationMethod | String | 是 | - | SCAN 或 MANUAL |
| manualReason | String | 否 | 最大 500 | MANUAL 时必填 |
| clientSubmissionId | String | 否 | 最大 100 | 客户端幂等回执标识 |
| photoIds | Array<String> | 否 | - | 已暂存照片 uploadId，最多 3 张且不得重复 |
| offlineSync | Boolean | 否 | - | 是否离线同步 |
| confirmNewRepair | Boolean | 否 | - | 确认在存在未结工单时仍新建报修 |

**`ResultItemInput` 字段**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| itemId | Long | 是 | @NotNull | 检查项快照 ID |
| outcome | String | 是 | @NotBlank | NORMAL 或 ABNORMAL |
| description | String | 否 | 最大 1000 | 检查结果描述；ABNORMAL 时必填 |
| decision | String | 否 | - | NORMAL 时必须为空；ABNORMAL 时为 DEFER/REPORT/LINK |
| decisionReason | String | 否 | 最大 1000 | DEFER 时必填 |
| repairGroup | String | 否 | 最大 100 | REPORT 时必填；同组异常合并为一个工单 |
| ticketNo | String | 否 | 最大 40 | LINK 时必填；必须为同设备未结束工单 |

**异常处置枚举**

| 值 | 含义 |
| :--- | :--- |
| DEFER | 暂不报修，记录原因 |
| REPORT | 明确报修，创建新工单 |
| LINK | 关联已有工单 |

### 响应（`SubmissionView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 提交 ID |
| taskId | Long | 是 | 任务 ID |
| employeeNo | String | 是 | 提交人工号 |
| submittedAt | OffsetDateTime | 是 | 提交时间 |
| verificationMethod | String | 是 | SCAN/MANUAL |
| manualReason | String | 否 | 手输核对原因 |
| items | Array<SubmissionItemView> | 是 | 检查项结果 |

**`SubmissionItemView` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| taskItemId | Long | 是 | 检查项快照 ID |
| name | String | 是 | 检查项名称 |
| standard | String | 是 | 检查标准 |
| outcome | String | 是 | NORMAL/ABNORMAL |
| description | String | 否 | 结果描述 |
| decision | String | 否 | 异常处置 |
| decisionReason | String | 否 | 处置原因 |
| ticketNo | String | 否 | 关联或新建工单号 |

---

## POST /api/tasks/{taskId}/photos — 暂存巡检照片

**入口**：`InspectionSubmissionController.stagePhoto`
**鉴权**：需要登录，且只能上传本人任务照片
**描述**：按 uploadId 幂等暂存照片；同一 uploadId 内容必须一致。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | taskId | Long | 是 | 任务 ID |
| Form/Query | uploadId | String | 是 | 照片标识，最大 100 |
| Part | photo | Binary | 是 | JPEG/PNG，最大 1 MB |

请求 Content-Type：`multipart/form-data`。

### 响应（`Map<String,String>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| uploadId | String | 是 | 已暂存照片标识 |

---

## GET /api/inspections/submissions/{submissionId}/photos/{index} — 获取巡检照片

**入口**：`InspectionSubmissionController.submissionPhoto`
**鉴权**：需要登录，且只能读取本人提交照片
**描述**：按索引返回巡检照片。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | submissionId | Long | 是 | 提交 ID |
| Path | index | Integer | 是 | 照片索引，从 0 开始 |

### 响应

二进制图片；`Content-Type` 由对象存储返回，缓存策略为 no-store。

---

## GET /api/equipment/{code}/history — 查询设备巡检历史

**入口**：`InspectionSubmissionController.history`
**鉴权**：需要 ADMIN 或 INSPECTOR 角色；非管理员只能看到本人提交
**描述**：返回指定设备的巡检提交历史。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | code | String | 是 | 设备编号 |

### 响应（`Array<SubmissionView>`）

字段同“提交巡检结果”。

---

## GET /api/admin/inspections/deferred — 查询全部暂不报修项

**入口**：`InspectionSubmissionController.deferred`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回所有 decision=DEFER 的检查项。

### 请求参数

无。

### 响应（`Array<DeferredView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| taskItemId | Long | 是 | 检查项快照 ID |
| deviceCode | String | 是 | 设备编号 |
| employeeNo | String | 是 | 提交人工号 |
| description | String | 否 | 异常描述 |
| decisionReason | String | 否 | 暂不报修原因 |
| followedUp | Boolean | 是 | 是否已后续处置 |

---

## GET /api/inspections/mine/deferred — 查询我的暂不报修项

**入口**：`InspectionSubmissionController.myDeferred`
**鉴权**：需要登录
**描述**：返回当前用户提交的 DEFER 检查项。

### 请求参数

无。

### 响应（`Array<DeferredView>`）

字段同“查询全部暂不报修项”。

---

## POST /api/inspections/items/{itemId}/follow-up — 后续报修或关联工单

**入口**：`InspectionSubmissionController.followUp`
**鉴权**：需要登录，且只能处置本人提交的 DEFER 项
**描述**：对暂不报修项后续选择 REPORT 新建工单，或 LINK 关联同设备未结束工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | itemId | Long | 是 | 提交检查项 ID |

**请求体（`FollowupInput`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| decision | String | 是 | @NotBlank | REPORT 或 LINK |
| ticketNo | String | 否 | - | LINK 时提供目标工单号 |

### 响应（`FollowupView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| decision | String | 是 | REPORT/LINK |
| ticketNo | String | 是 | 新建或关联的工单号 |