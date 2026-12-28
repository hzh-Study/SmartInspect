# 演示数据 API 文档

> 协议：HTTP REST
> 基础路径：`/api/admin/demo`
> 入口类：`DemoDataController`
> 鉴权：需要 `ROLE_ADMIN`

---

## 接口列表

| 序号 | 路径 | 方法 | 功能 | 需要鉴权 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | /api/admin/demo/seed | POST | 写入演示数据 | 是（ROLE_ADMIN） |
| 2 | /api/admin/demo/reset | POST | 重置演示业务数据 | 是（ROLE_ADMIN） |

---

## POST /api/admin/demo/seed — 写入演示数据

**入口**：`DemoDataController.seed`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：创建演示账号、设备、检查项、计划、任务和示例工单；重复执行保持幂等。

### 请求参数

无请求参数。

### 响应（`Map<String,Object>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| inspector | String | 是 | 演示巡检员工号 |
| technician | String | 是 | 演示维修工工号 |
| equipment | String | 是 | 演示设备编号 |
| plan | Long | 是 | 演示计划 ID |

---

## POST /api/admin/demo/reset — 重置演示业务数据

**入口**：`DemoDataController.reset`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：删除演示业务表数据但保留账号；必须提交确认标识。

### 请求参数

**请求体（`ResetInput`）**

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| confirm | String | 是 | 必须为 `RESET_SMARTINSPECT_DEMO`，否则返回 400 |

### 响应（`Map<String,Object>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| reset | Boolean | 是 | 是否已重置，固定为 `true` |
| preservedAccounts | Long | 是 | 保留的账号数量 |