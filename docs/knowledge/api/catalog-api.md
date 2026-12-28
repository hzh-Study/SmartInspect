# 设备目录 API 文档

> 协议：HTTP REST
> 基础路径：`/api/admin`、`/api/equipment`
> 入口类：`CatalogController`
> 鉴权：`/api/admin/**` 需要 `ROLE_ADMIN`；`/api/equipment/lookup` 需要登录

---

## 接口列表

| 序号 | 路径 | 方法 | 功能 | 需要鉴权 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | /api/admin/locations | GET | 查询位置列表 | 是（ROLE_ADMIN） |
| 2 | /api/admin/locations | POST | 创建位置 | 是（ROLE_ADMIN） |
| 3 | /api/admin/categories | GET | 查询设备分类 | 是（ROLE_ADMIN） |
| 4 | /api/admin/categories | POST | 创建设备分类 | 是（ROLE_ADMIN） |
| 5 | /api/admin/equipment | GET | 查询设备列表 | 是（ROLE_ADMIN） |
| 6 | /api/admin/equipment/search | GET | 搜索设备 | 是（ROLE_ADMIN） |
| 7 | /api/admin/equipment/{equipmentId}/label | GET | 获取设备标签 | 是（ROLE_ADMIN） |
| 8 | /api/admin/categories/{categoryId} | DELETE | 删除设备分类 | 是（ROLE_ADMIN） |
| 9 | /api/admin/locations/{locationId} | DELETE | 删除位置 | 是（ROLE_ADMIN） |
| 10 | /api/admin/equipment | POST | 创建设备 | 是（ROLE_ADMIN） |
| 11 | /api/admin/equipment/{equipmentId}/disable-impact | GET | 查询停用影响 | 是（ROLE_ADMIN） |
| 12 | /api/admin/equipment/{equipmentId}/disable | POST | 停用设备 | 是（ROLE_ADMIN） |
| 13 | /api/admin/equipment/{equipmentId}/enable | POST | 恢复设备 | 是（ROLE_ADMIN） |
| 14 | /api/admin/equipment/{equipmentId}/archive | POST | 归档设备 | 是（ROLE_ADMIN） |
| 15 | /api/admin/equipment/{equipmentId}/inspection-items | GET | 查询检查项 | 是（ROLE_ADMIN） |
| 16 | /api/admin/equipment/{equipmentId}/inspection-items | POST | 创建检查项 | 是（ROLE_ADMIN） |
| 17 | /api/equipment/lookup | GET | 按编号查询启用设备 | 是 |

---

## GET /api/admin/locations — 查询位置列表

**入口**：`CatalogController.locations`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回全部设施位置。

### 请求参数

无。

### 响应（`Array<LocationView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 位置 ID |
| name | String | 是 | 位置名称 |
| parentId | Long | 否 | 上级位置 ID |
| parentName | String | 否 | 上级位置名称 |

---

## POST /api/admin/locations — 创建位置

**入口**：`CatalogController.createLocation`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：创建位置，可指定上级位置。

### 请求参数

**请求体（`CreateLocation`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | 是 | @NotBlank，最大 120 | 位置名称 |
| parentId | Long | 否 | - | 上级位置 ID |

### 响应（`LocationView`）

字段同“查询位置列表”。

---

## GET /api/admin/categories — 查询设备分类

**入口**：`CatalogController.categories`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回全部设备分类。

### 请求参数

无。

### 响应（`Array<CategoryView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 分类 ID |
| name | String | 是 | 分类名称 |

---

## POST /api/admin/categories — 创建设备分类

**入口**：`CatalogController.createCategory`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：创建设备分类；名称重复时返回 409。

### 请求参数

**请求体（`CreateCategory`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | 是 | @NotBlank，最大 100 | 分类名称 |

### 响应（`CategoryView`）

字段同“查询设备分类”。

---

## GET /api/admin/equipment — 查询设备列表

**入口**：`CatalogController.equipment`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回全部设备及维修状态。

### 请求参数

无。

### 响应（`Array<EquipmentView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 设备 ID |
| code | String | 是 | 设备编号 |
| name | String | 是 | 设备名称 |
| category | String | 是 | 分类名称 |
| location | String | 是 | 位置名称 |
| status | String | 是 | 设备状态 |
| repairStatus | String | 是 | 维修状态：NORMAL/FAULT/REPAIRING/DISABLED |
| ownerEmployeeNo | String | 否 | 责任人工号 |

---

## GET /api/admin/equipment/search — 搜索设备

**入口**：`CatalogController.searchEquipment`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：按关键字、分类、位置（含下级）、状态和责任人筛选设备。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Query | q | String | 否 | 关键字，匹配编号、名称、分类、位置 |
| Query | categoryId | Long | 否 | 分类 ID |
| Query | locationId | Long | 否 | 位置 ID，含下级位置 |
| Query | status | String | 否 | 设备状态 |
| Query | ownerEmployeeNo | String | 否 | 责任人工号 |

### 响应（`Array<EquipmentView>`）

字段同“查询设备列表”。

---

## GET /api/admin/equipment/{equipmentId}/label — 获取设备标签

**入口**：`CatalogController.label`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回设备标签和二维码载荷。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | equipmentId | Long | 是 | 设备 ID |

### 响应（`LabelView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| code | String | 是 | 设备编号 |
| name | String | 是 | 设备名称 |
| category | String | 是 | 分类名称 |
| location | String | 是 | 位置名称 |
| qrPayload | String | 是 | 二维码载荷，格式 `SMARTINSPECT:{code}` |

---

## DELETE /api/admin/categories/{categoryId} — 删除设备分类

**入口**：`CatalogController.deleteCategory`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：删除未被设备引用的分类。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | categoryId | Long | 是 | 分类 ID |

### 响应（`Map<String,Object>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| deleted | Boolean | 是 | 固定为 `true` |

---

## DELETE /api/admin/locations/{locationId} — 删除位置

**入口**：`CatalogController.deleteLocation`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：删除未被设备或下级位置引用的位置。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | locationId | Long | 是 | 位置 ID |

### 响应（`Map<String,Object>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| deleted | Boolean | 是 | 固定为 `true` |

---

## POST /api/admin/equipment — 创建设备

**入口**：`CatalogController.createEquipment`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：创建设备并设置责任人。

### 请求参数

**请求体（`CreateEquipment`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| code | String | 是 | @NotBlank，最大 64 | 设备编号 |
| name | String | 是 | @NotBlank，最大 160 | 设备名称 |
| categoryId | Long | 是 | @NotNull | 分类 ID |
| locationId | Long | 是 | @NotNull | 位置 ID |
| ownerEmployeeNo | String | 是 | @NotBlank，最大 64 | 责任人工号 |

### 响应（`EquipmentView`）

字段同“查询设备列表”。

---

## GET /api/admin/equipment/{equipmentId}/disable-impact — 查询停用影响

**入口**：`CatalogController.disableImpact`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回停用设备将影响的未来任务、逾期任务和未结工单。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | equipmentId | Long | 是 | 设备 ID |

### 响应（`DisableImpact`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| futureTasks | Array<TaskImpact> | 是 | 未来待执行任务 |
| overdueTasks | Array<TaskImpact> | 是 | 逾期任务 |
| openRepairTickets | Array<String> | 是 | 未结工单号 |

**`TaskImpact` 字段**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 任务 ID |
| executeDate | LocalDate | 是 | 执行日期 |
| windowEnd | LocalTime | 是 | 截止时间 |
| status | String | 是 | 任务状态 |

---

## POST /api/admin/equipment/{equipmentId}/disable — 停用设备

**入口**：`CatalogController.disable`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：停用设备并取消其未来待执行任务。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | equipmentId | Long | 是 | 设备 ID |

**请求体（`DisableEquipment`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| reason | String | 是 | @NotBlank，最大 1000 | 停用原因 |

### 响应（`EquipmentView`）

字段同“查询设备列表”。

---

## POST /api/admin/equipment/{equipmentId}/enable — 恢复设备

**入口**：`CatalogController.enable`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：将 DISABLED 设备恢复为启用状态。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | equipmentId | Long | 是 | 设备 ID |

### 响应（`EquipmentView`）

字段同“查询设备列表”。

---

## POST /api/admin/equipment/{equipmentId}/archive — 归档设备

**入口**：`CatalogController.archive`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：归档已停用且无未结工单的设备。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | equipmentId | Long | 是 | 设备 ID |

### 响应（`EquipmentView`）

字段同“查询设备列表”。

---

## GET /api/admin/equipment/{equipmentId}/inspection-items — 查询检查项

**入口**：`CatalogController.inspectionItems`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：按排序号返回设备检查项。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | equipmentId | Long | 是 | 设备 ID |

### 响应（`Array<InspectionItemView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| id | Long | 是 | 检查项 ID |
| name | String | 是 | 检查项名称 |
| standard | String | 是 | 检查标准 |
| sortOrder | Integer | 是 | 排序号 |

---

## POST /api/admin/equipment/{equipmentId}/inspection-items — 创建检查项

**入口**：`CatalogController.createInspectionItem`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：为设备创建检查项。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | equipmentId | Long | 是 | 设备 ID |

**请求体（`CreateInspectionItem`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | 是 | @NotBlank，最大 160 | 检查项名称 |
| standard | String | 是 | @NotBlank，最大 500 | 检查标准 |
| sortOrder | Integer | 是 | - | 排序号 |

### 响应（`InspectionItemView`）

字段同“查询检查项”。

---

## GET /api/equipment/lookup — 按编号查询启用设备

**入口**：`CatalogController.lookup`
**鉴权**：需要登录
**描述**：按编号查询 ENABLED 设备及其检查项，常用于扫码。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Query | code | String | 是 | 设备编号，@NotBlank |

### 响应（`DeviceCard`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| code | String | 是 | 设备编号 |
| name | String | 是 | 设备名称 |
| category | String | 是 | 分类名称 |
| location | String | 是 | 位置名称 |
| status | String | 是 | 设备状态 |
| repairStatus | String | 是 | 维修状态 |
| inspectionItems | Array<InspectionItemView> | 是 | 检查项列表，字段同“查询检查项” |