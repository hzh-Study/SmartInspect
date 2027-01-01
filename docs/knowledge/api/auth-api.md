# 认证、组织与平台管理 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## AdminAccountController.java

入口类：`AdminAccountController`；类级路径：`/api/admin/accounts`。

### GET /api/admin/accounts

源码位置：`backend/src/main/java/com/smartinspect/auth/AdminAccountController.java:34`

方法签名：`List<AccountView> list(org.springframework.security.core.Authentication actor)`

响应类型：`List<AccountView>`。

### POST /api/admin/accounts

源码位置：`backend/src/main/java/com/smartinspect/auth/AdminAccountController.java:40`

方法签名：`@ResponseStatus(HttpStatus.CREATED) CreatedAccount create(@Valid @RequestBody CreateAccount input,org.springframework.security.core.Authentication actor)`

请求体类型：`CreateAccount`（字段见本入口类的数据结构）。

### POST /api/admin/accounts/{employeeNo}/reset-password

源码位置：`backend/src/main/java/com/smartinspect/auth/AdminAccountController.java:61`

方法签名：`ResetPasswordResult resetPassword(@PathVariable String employeeNo,org.springframework.security.core.Authentication actor)`

响应类型：`ResetPasswordResult`。

### POST /api/admin/accounts/{employeeNo}/handover

源码位置：`backend/src/main/java/com/smartinspect/auth/AdminAccountController.java:75`

方法签名：`@Transactional HandoverView handover(@PathVariable String employeeNo,@Valid @RequestBody HandoverRequest input,org.springframework.security.core.Authentication actor)`

请求体类型：`HandoverRequest`（字段见本入口类的数据结构）。

### POST /api/admin/accounts/{employeeNo}/disable

源码位置：`backend/src/main/java/com/smartinspect/auth/AdminAccountController.java:76`

方法签名：`@Transactional AccountView disable(@PathVariable String employeeNo,@Valid @RequestBody DisableRequest request,org.springframework.security.core.Authentication actor)`

请求体类型：`DisableRequest`（字段见本入口类的数据结构）。

### POST /api/admin/accounts/{employeeNo}/roles

源码位置：`backend/src/main/java/com/smartinspect/auth/AdminAccountController.java:77`

方法签名：`@Transactional AccountView updateRoles(@PathVariable String employeeNo,@Valid @RequestBody RolesRequest request,org.springframework.security.core.Authentication actor)`

请求体类型：`RolesRequest`（字段见本入口类的数据结构）。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record DisableRequest(@NotBlank @Size(max=1000) String reason)`
- `record RolesRequest(@NotEmpty Set<Role> roles,@NotBlank @Size(max=1000) String reason)`
- `record HandoverRequest(String inspector,String technician,String owner,@NotBlank @Size(max=1000) String reason)`
- `record HandoverView(int plans,int tasks,int repairs,int equipment)`
- `record CreateAccount(@NotBlank @Size(max = 64) String employeeNo, @NotBlank @Size(max = 120) String name, @NotEmpty Set<Role> roles,Long departmentId)`
- `record AccountView(String employeeNo, String name, Set<Role> roles, boolean enabled, boolean mustChangePassword,Long departmentId)`
- `record CreatedAccount(AccountView account, String temporaryPassword)`
- `record ResetPasswordResult(String temporaryPassword, boolean mustChangePassword)`

## ApiCredentialController.java

入口类：`ApiCredentialController`；类级路径：`/api/org/api-credentials`。

### GET /api/org/api-credentials

源码位置：`backend/src/main/java/com/smartinspect/auth/ApiCredentialController.java:27`

方法签名：`List<CredentialView> list(Authentication actor)`

响应类型：`List<CredentialView>`。

### POST /api/org/api-credentials

源码位置：`backend/src/main/java/com/smartinspect/auth/ApiCredentialController.java:28`

方法签名：`@ResponseStatus(HttpStatus.CREATED) Created create(@Valid @RequestBody CreateRequest input,Authentication actor)`

请求体类型：`CreateRequest`（字段见本入口类的数据结构）。

### DELETE /api/org/api-credentials/{id}

源码位置：`backend/src/main/java/com/smartinspect/auth/ApiCredentialController.java:34`

方法签名：`@ResponseStatus(HttpStatus.NO_CONTENT) void revoke(@PathVariable long id)`


### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record CreateRequest(@NotBlank @Size(max=100) String label,@NotEmpty List<@NotBlank String> scopes)`
- `record CredentialView(long id,String label,List<String> scopes,String createdBy,java.time.OffsetDateTime createdAt,java.time.OffsetDateTime lastUsedAt,java.time.OffsetDateTime revokedAt)`
- `record Created(long id,String apiKey,String message)`

## AuditLogController.java

入口类：`AuditLogController`；类级路径：`/api/admin/audit-logs`。

### GET /api/admin/audit-logs

源码位置：`backend/src/main/java/com/smartinspect/auth/AuditLogController.java:24`

方法签名：`List<AuditRow> list(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(required=false) String employeeNo,@RequestParam(required=false) String path)`

响应类型：`List<AuditRow>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/admin/audit-logs/export

源码位置：`backend/src/main/java/com/smartinspect/auth/AuditLogController.java:27`

方法签名：`ResponseEntity<byte[]> export(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(required=false) String employeeNo,@RequestParam(required=false) String path)`

查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。
响应为二进制内容；具体内容类型按方法实现设置。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record AuditRow(OffsetDateTime createdAt,String employeeNo,String method,String path,int responseStatus)`

## AuthController.java

入口类：`AuthController`；类级路径：`/api/auth`。

### GET /api/auth/csrf

源码位置：`backend/src/main/java/com/smartinspect/auth/AuthController.java:40`

方法签名：`CsrfToken csrfToken(CsrfToken token)`

响应类型：`CsrfToken`。

### POST /api/auth/login

源码位置：`backend/src/main/java/com/smartinspect/auth/AuthController.java:43`

方法签名：`@Transactional LoginResponse login(@Valid @RequestBody LoginRequest input, HttpServletRequest request, HttpServletResponse response)`

请求体类型：`LoginRequest`（字段见本入口类的数据结构）。

### POST /api/auth/password

源码位置：`backend/src/main/java/com/smartinspect/auth/AuthController.java:71`

方法签名：`void changePassword(@Valid @RequestBody ChangePasswordRequest input, Authentication authentication)`

请求体类型：`ChangePasswordRequest`（字段见本入口类的数据结构）。
响应类型：`void`。

### GET /api/auth/me

源码位置：`backend/src/main/java/com/smartinspect/auth/AuthController.java:81`

方法签名：`LoginResponse me(Authentication authentication)`

响应类型：`LoginResponse`。

### POST /api/auth/logout

源码位置：`backend/src/main/java/com/smartinspect/auth/AuthController.java:88`

方法签名：`@ResponseStatus(HttpStatus.NO_CONTENT) void logout(HttpServletRequest request)`


### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record LoginRequest(@NotBlank String enterpriseCode, @NotBlank String employeeNo, @NotBlank String password, String channel)`
- `record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 12, max = 128) String newPassword)`
- `record LoginResponse(String enterpriseCode, String employeeNo, String name, java.util.List<String> roles, boolean mustChangePassword)`

## BillingController.java

入口类：`BillingController`；类级路径：`/api/admin/billing`。

### GET /api/admin/billing/plans

源码位置：`backend/src/main/java/com/smartinspect/auth/BillingController.java:24`

方法签名：`List<PlanView> plans()`

响应类型：`List<PlanView>`。

### GET /api/admin/billing/usage

源码位置：`backend/src/main/java/com/smartinspect/auth/BillingController.java:25`

方法签名：`PlanQuotaService.Usage usage(Authentication actor)`

响应类型：`PlanQuotaService.Usage`。

### POST /api/admin/billing/plan

源码位置：`backend/src/main/java/com/smartinspect/auth/BillingController.java:26`

方法签名：`PlanQuotaService.Usage choosePlan(@Valid @RequestBody PlanRequest input,Authentication actor)`

请求体类型：`PlanRequest`（字段见本入口类的数据结构）。
响应类型：`PlanQuotaService.Usage`。

### POST /api/admin/billing/invoices/current

源码位置：`backend/src/main/java/com/smartinspect/auth/BillingController.java:27`

方法签名：`InvoiceView createCurrentInvoice(Authentication actor)`

响应类型：`InvoiceView`。

### GET /api/admin/billing/invoices

源码位置：`backend/src/main/java/com/smartinspect/auth/BillingController.java:28`

方法签名：`List<InvoiceView> invoices(Authentication actor)`

响应类型：`List<InvoiceView>`。

### POST /api/admin/billing/invoices/{id}/simulate-settle

源码位置：`backend/src/main/java/com/smartinspect/auth/BillingController.java:29`

方法签名：`InvoiceView simulateSettle(@PathVariable long id,Authentication actor)`

响应类型：`InvoiceView`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record PlanView(String code,String name,int deviceLimit,int userLimit,int aiMonthlyLimit,long simulatedMonthlyPriceFen,boolean simulated)`
- `record PlanRequest(@NotBlank String planCode)`
- `record InvoiceView(long id,LocalDate billingMonth,String planCode,long amountFen,String status,OffsetDateTime createdAt,OffsetDateTime paidAt)`

## OrganizationController.java

入口类：`OrganizationController`；类级路径：`/api/org`。

### GET /api/org/departments

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:25`

方法签名：`List<DepartmentView> departments(Authentication actor)`

响应类型：`List<DepartmentView>`。

### POST /api/org/departments

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:30`

方法签名：`@ResponseStatus(HttpStatus.CREATED) DepartmentView create(@Valid @RequestBody CreateDepartment input, Authentication actor)`

请求体类型：`CreateDepartment`（字段见本入口类的数据结构）。

### PUT /api/org/departments/{id}

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:38`

方法签名：`@Transactional DepartmentView updateDepartment(@PathVariable Long id, @Valid @RequestBody CreateDepartment input, Authentication actor)`

请求体类型：`CreateDepartment`（字段见本入口类的数据结构）。

### GET /api/org/permissions

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:54`

方法签名：`List<String> permissions()`

响应类型：`List<String>`。

### GET /api/org/roles

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:57`

方法签名：`List<RoleView> roles(Authentication actor)`

响应类型：`List<RoleView>`。

### GET /api/org/locations

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:67`

方法签名：`List<LocationSummary> locations(Authentication actor)`

响应类型：`List<LocationSummary>`。

### POST /api/org/locations

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:73`

方法签名：`@ResponseStatus(HttpStatus.CREATED) @Transactional LocationSummary createLocation(@Valid @RequestBody CreateDepartment input, Authentication actor)`

请求体类型：`CreateDepartment`（字段见本入口类的数据结构）。

### PUT /api/org/locations/{id}

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:84`

方法签名：`@Transactional LocationSummary updateLocation(@PathVariable Long id, @Valid @RequestBody CreateDepartment input, Authentication actor)`

请求体类型：`CreateDepartment`（字段见本入口类的数据结构）。

### GET /api/org/accounts

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:101`

方法签名：`List<OrganizationAccount> accounts(Authentication actor)`

响应类型：`List<OrganizationAccount>`。

### POST /api/org/accounts

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:107`

方法签名：`@ResponseStatus(HttpStatus.CREATED) @Transactional NewOrganizationAccount createAccount(@Valid @RequestBody NewAccount input, Authentication actor)`

请求体类型：`NewAccount`（字段见本入口类的数据结构）。

### POST /api/org/roles

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:121`

方法签名：`@ResponseStatus(HttpStatus.CREATED) @Transactional RoleView createRole(@Valid @RequestBody CreateRole input, Authentication actor)`

请求体类型：`CreateRole`（字段见本入口类的数据结构）。

### PUT /api/org/roles/{id}

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:130`

方法签名：`@Transactional RoleView updateRole(@PathVariable Long id, @Valid @RequestBody CreateRole input, Authentication actor)`

请求体类型：`CreateRole`（字段见本入口类的数据结构）。

### POST /api/org/accounts/{employeeNo}/roles

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:161`

方法签名：`@Transactional void assignRoles(@PathVariable String employeeNo, @Valid @RequestBody AssignRoles input, Authentication actor)`

请求体类型：`AssignRoles`（字段见本入口类的数据结构）。

### GET /api/org/accounts/{employeeNo}/roles

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:174`

方法签名：`List<RoleSummary> assignedRoles(@PathVariable String employeeNo, Authentication actor)`

响应类型：`List<RoleSummary>`。

### POST /api/org/accounts/{employeeNo}/department

源码位置：`backend/src/main/java/com/smartinspect/auth/OrganizationController.java:182`

方法签名：`@Transactional DepartmentAssignment assignDepartment(@PathVariable String employeeNo, @Valid @RequestBody AssignDepartment input, Authentication actor)`

请求体类型：`AssignDepartment`（字段见本入口类的数据结构）。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record CreateDepartment(@NotBlank @Size(max=120) String name, Long parentId)`
- `record CreateRole(@NotBlank @Size(max=120) String name, List<String> permissions, List<Long> departmentIds, List<Long> locationIds)`
- `record AssignRoles(List<Long> roleIds)`
- `record AssignDepartment(Long departmentId)`
- `record DepartmentAssignment(Long departmentId)`
- `record OrganizationAccount(String employeeNo, String name, Long departmentId)`
- `record NewAccount(@NotBlank @Size(max=64) String employeeNo, @NotBlank @Size(max=120) String name, Long departmentId)`
- `record NewOrganizationAccount(String employeeNo, String temporaryPassword, Long departmentId)`
- `record RoleView(Long id, String name, List<String> permissions, List<Long> departmentIds, List<Long> locationIds)`
- `record RoleSummary(Long id, String name)`
- `record LocationSummary(Long id, String name, Long parentId)`
- `record DepartmentView(Long id, String name, Long parentId)`

## PlatformController.java

入口类：`PlatformController`；类级路径：`/api/platform`。

### POST /api/platform/login

源码位置：`backend/src/main/java/com/smartinspect/auth/PlatformController.java:38`

方法签名：`java.util.Map<String, Boolean> login(@Valid @RequestBody PlatformLogin input, HttpServletRequest request, HttpServletResponse response)`

请求体类型：`PlatformLogin`（字段见本入口类的数据结构）。
响应类型：`java.util.Map<String, Boolean>`。

### POST /api/platform/enterprises

源码位置：`backend/src/main/java/com/smartinspect/auth/PlatformController.java:53`

方法签名：`@ResponseStatus(HttpStatus.CREATED) @Transactional java.util.Map<String, String> create(@Valid @RequestBody CreateEnterprise input)`

请求体类型：`CreateEnterprise`（字段见本入口类的数据结构）。

### GET /api/platform/enterprises

源码位置：`backend/src/main/java/com/smartinspect/auth/PlatformController.java:67`

方法签名：`List<PlatformEnterpriseView> enterprises()`

响应类型：`List<PlatformEnterpriseView>`。

### POST /api/platform/enterprises/{code}/disable

源码位置：`backend/src/main/java/com/smartinspect/auth/PlatformController.java:69`

方法签名：`@Transactional PlatformEnterpriseView disable(@PathVariable String code)`


### POST /api/platform/enterprises/{code}/enable

源码位置：`backend/src/main/java/com/smartinspect/auth/PlatformController.java:71`

方法签名：`@Transactional PlatformEnterpriseView enable(@PathVariable String code)`


### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record PlatformEnterpriseView(String code,String name,boolean enabled,String plan,java.time.OffsetDateTime trialStartedAt,java.time.OffsetDateTime trialEndsAt,int deviceLimit,int userLimit)`
- `record PlatformLogin(@NotBlank String username, @NotBlank String password)`
- `record CreateEnterprise(@NotBlank @Size(max=64) String code, @NotBlank @Size(max=120) String name, @NotBlank @Size(max=64) String adminEmployeeNo, @NotBlank @Size(max=120) String adminName, @NotBlank @Size(min=12, max=128) String adminPassword)`

## TrialRegistrationController.java

入口类：`TrialRegistrationController`；类级路径：`/api/public/trial`。

### GET /api/public/trial

源码位置：`backend/src/main/java/com/smartinspect/auth/TrialRegistrationController.java:26`

方法签名：`java.util.Map<String,Object> configuration()`

响应类型：`java.util.Map<String,Object>`。

### POST /api/public/trial

源码位置：`backend/src/main/java/com/smartinspect/auth/TrialRegistrationController.java:27`

方法签名：`@ResponseStatus(HttpStatus.CREATED) @Transactional RegistrationView register(@Valid @RequestBody TrialRequest input)`

请求体类型：`TrialRequest`（字段见本入口类的数据结构）。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record TrialRequest(@NotBlank @Pattern(regexp="[a-z][a-z0-9-]{2,63}") String enterpriseCode,@NotBlank @Size(max=120) String enterpriseName, @NotBlank @Pattern(regexp="[A-Za-z0-9._-]{2,64}") String adminEmployeeNo,@NotBlank @Size(max=120) String adminName, @NotBlank @Email @Size(max=254) String contactEmail,@NotBlank @Size(min=12,max=128) String adminPassword,@NotBlank @Size(max=128) String verificationCode)`
- `record RegistrationView(String enterpriseCode,OffsetDateTime trialEndsAt,int trialDays,int deviceLimit,int userLimit)`


#### 外部响应类型

- `PlanQuotaService.Usage`（来源：`backend/src/main/java/com/smartinspect/PlanQuotaService.java`）：`plan` (String), `devices` (long), `deviceLimit` (int), `users` (long), `userLimit` (int), `aiUnits` (long), `aiLimit` (int), `trialEndsAt` (OffsetDateTime)。
