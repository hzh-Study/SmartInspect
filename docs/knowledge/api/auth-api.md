# 认证与账号 API 文档

> 协议：HTTP REST
> 基础路径：`/api/auth`、`/api/admin/accounts`
> 入口类：`AuthController`、`AdminAccountController`
> 鉴权：`/api/auth/csrf`、`/api/auth/login` 匿名；其余接口需登录；`/api/admin/accounts/**` 还要求 `ROLE_ADMIN`

---

## 接口列表

| 序号 | 路径 | 方法 | 功能 | 需要鉴权 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | /api/auth/csrf | GET | 获取 CSRF Token | 否 |
| 2 | /api/auth/login | POST | 登录 | 否 |
| 3 | /api/auth/password | POST | 修改密码 | 是 |
| 4 | /api/auth/me | GET | 获取当前登录用户 | 是 |
| 5 | /api/auth/logout | POST | 退出登录 | 是 |
| 6 | /api/admin/accounts | GET | 查询账号列表 | 是（ROLE_ADMIN） |
| 7 | /api/admin/accounts | POST | 创建账号 | 是（ROLE_ADMIN） |
| 8 | /api/admin/accounts/{employeeNo}/reset-password | POST | 重置密码 | 是（ROLE_ADMIN） |
| 9 | /api/admin/accounts/{employeeNo}/handover | POST | 交接在办工作 | 是（ROLE_ADMIN） |
| 10 | /api/admin/accounts/{employeeNo}/disable | POST | 禁用账号 | 是（ROLE_ADMIN） |
| 11 | /api/admin/accounts/{employeeNo}/roles | POST | 更新角色 | 是（ROLE_ADMIN） |

---

## GET /api/auth/csrf — 获取 CSRF Token

**入口**：`AuthController.csrfToken`
**鉴权**：不需要（permitAll）
**描述**：返回当前会话的 CSRF Token。

### 请求参数

无。

### 响应（`CsrfToken`）

项目源码未定义该响应体字段；以下为框架 `CsrfToken` 的常见序列化属性，字段名需结合实际 Spring Security 版本确认。

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| tokenValue | String | 是 | CSRF 令牌值 <!-- TODO: 待确认 --> |
| parameterName | String | 是 | 请求参数名 <!-- TODO: 待确认 --> |
| headerName | String | 是 | 请求头名 <!-- TODO: 待确认 --> |

---

## POST /api/auth/login — 登录

**入口**：`AuthController.login`
**鉴权**：不需要（permitAll）
**描述**：按工号和密码登录；`channel=ADMIN` 时要求账号具有管理员角色。

### 请求参数

**请求体（`LoginRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | @NotBlank | 工号 |
| password | String | 是 | @NotBlank | 密码 |
| channel | String | 否 | - | 登录渠道；`ADMIN` 表示管理后台 |

### 响应（`LoginResponse`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | 工号 |
| name | String | 是 | 姓名 |
| roles | Array<String> | 是 | 角色名列表；角色枚举见下表 |
| mustChangePassword | Boolean | 是 | 是否必须修改密码 |

**角色枚举（`Role`）**

| 值 | 含义 |
| :--- | :--- |
| ADMIN | 管理员 |
| EMPLOYEE | 员工 |
| INSPECTOR | 巡检员 |
| TECHNICIAN | 维修工 |

---

## POST /api/auth/password — 修改密码

**入口**：`AuthController.changePassword`
**鉴权**：需要（已登录用户）
**描述**：校验当前密码并设置新密码。

### 请求参数

**请求体（`ChangePasswordRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| currentPassword | String | 是 | @NotBlank | 当前密码 |
| newPassword | String | 是 | @NotBlank，长度 12-128 | 新密码 |

### 响应

无响应体（HTTP 200）。

---

## GET /api/auth/me — 获取当前登录用户

**入口**：`AuthController.me`
**鉴权**：需要（已登录用户）
**描述**：返回当前登录账号信息；账号被禁用时返回 401。

### 请求参数

无。

### 响应（`LoginResponse`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | 工号 |
| name | String | 是 | 姓名 |
| roles | Array<String> | 是 | 角色名列表 |
| mustChangePassword | Boolean | 是 | 是否必须修改密码 |

---

## POST /api/auth/logout — 退出登录

**入口**：`AuthController.logout`
**鉴权**：需要（已登录用户）
**描述**：清除 SecurityContext 并失效会话。

### 请求参数

无。

### 响应

无响应体（HTTP 204）。

---

## GET /api/admin/accounts — 查询账号列表

**入口**：`AdminAccountController.list`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：返回全部账号。

### 请求参数

无。

### 响应（`Array<AccountView>`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | 工号 |
| name | String | 是 | 姓名 |
| roles | Array<enum Role> | 是 | 角色集合 |
| enabled | Boolean | 是 | 是否启用 |
| mustChangePassword | Boolean | 是 | 是否必须修改密码 |

---

## POST /api/admin/accounts — 创建账号

**入口**：`AdminAccountController.create`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：创建非管理员账号，并返回一次性初始密码；系统会自动补充 `EMPLOYEE` 角色。

### 请求参数

**请求体（`CreateAccount`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | @NotBlank，最大 64 | 工号 |
| name | String | 是 | @NotBlank，最大 120 | 姓名 |
| roles | Array<enum Role> | 是 | @NotEmpty | 初始角色；不允许直接创建 ADMIN |

### 响应（`CreatedAccount`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| account | AccountView | 是 | 新账号信息，字段同“查询账号列表” |
| temporaryPassword | String | 是 | 一次性初始密码 |

---

## POST /api/admin/accounts/{employeeNo}/reset-password — 重置密码

**入口**：`AdminAccountController.resetPassword`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：为指定账号生成临时密码。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | employeeNo | String | 是 | 工号 |

### 响应（`ResetPasswordResult`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| temporaryPassword | String | 是 | 新临时密码 |
| mustChangePassword | Boolean | 是 | 是否要求修改密码 |

---

## POST /api/admin/accounts/{employeeNo}/handover — 交接在办工作

**入口**：`AdminAccountController.handover`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：交接巡检计划、待办任务、维修工单和设备责任人；交接结果写入账号审计。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | employeeNo | String | 是 | 被交接账号工号 |

**请求体（`HandoverRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| inspector | String | 否 | - | 巡检工作接手人工号 |
| technician | String | 否 | - | 维修工作接手人工号 |
| owner | String | 否 | - | 设备责任人工号 |
| reason | String | 是 | @NotBlank，最大 1000 | 交接原因 |

### 响应（`HandoverView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| plans | Integer | 是 | 交接的巡检计划数 |
| tasks | Integer | 是 | 交接的待办任务数 |
| repairs | Integer | 是 | 交接的维修工单数 |
| equipment | Integer | 是 | 交接的设备数 |

---

## POST /api/admin/accounts/{employeeNo}/disable — 禁用账号

**入口**：`AdminAccountController.disable`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：禁用账号；若账号仍有在办工作或为最后一名管理员则拒绝。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | employeeNo | String | 是 | 工号 |

**请求体（`DisableRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| reason | String | 是 | @NotBlank，最大 1000 | 禁用原因 |

### 响应（`AccountView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | 工号 |
| name | String | 是 | 姓名 |
| roles | Array<enum Role> | 是 | 角色集合 |
| enabled | Boolean | 是 | 是否启用 |
| mustChangePassword | Boolean | 是 | 是否必须修改密码 |

---

## POST /api/admin/accounts/{employeeNo}/roles — 更新角色

**入口**：`AdminAccountController.updateRoles`
**鉴权**：需要 `ROLE_ADMIN`
**描述**：更新账号角色；系统会自动补充 `EMPLOYEE`，并校验在办工作与最后管理员约束。

### 请求参数

| 位置 | 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Path | employeeNo | String | 是 | 工号 |

**请求体（`RolesRequest`）**

| 字段名 | 类型 | 必填 | 校验规则 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| roles | Array<enum Role> | 是 | @NotEmpty | 目标角色集合 |
| reason | String | 是 | @NotBlank，最大 1000 | 变更原因 |

### 响应（`AccountView`）

| 字段名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| employeeNo | String | 是 | 工号 |
| name | String | 是 | 姓名 |
| roles | Array<enum Role> | 是 | 角色集合 |
| enabled | Boolean | 是 | 是否启用 |
| mustChangePassword | Boolean | 是 | 是否必须修改密码 |