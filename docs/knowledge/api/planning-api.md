# 计划与任务 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## OpenInspectionApiController.java

入口类：`OpenInspectionApiController`；类级路径：`/api/open/v1/inspections`。

### GET /api/open/v1/inspections

源码位置：`backend/src/main/java/com/smartinspect/planning/OpenInspectionApiController.java:12`

方法签名：`List<TaskView> list()`

响应类型：`List<TaskView>`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record TaskView(long id,String executeDate,String equipmentCode,String equipmentName,String status,String assigneeEmployeeNo)`

## PlanningController.java

入口类：`PlanningController`；类级路径：`无`。

### GET /api/admin/plans

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:45`

方法签名：`List<PlanView> listPlans()`

响应类型：`List<PlanView>`。

### POST /api/admin/plans

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:48`

方法签名：`@ResponseStatus(HttpStatus.CREATED) PlanView create(@Valid @RequestBody CreatePlan input, Authentication actor)`

请求体类型：`CreatePlan`（字段见本入口类的数据结构）。

### GET /api/admin/plans/{planId}/preview

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:77`

方法签名：`Preview preview(@PathVariable Long planId)`

响应类型：`Preview`。

### POST /api/admin/tasks/extra

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:91`

方法签名：`@ResponseStatus(HttpStatus.CREATED) PublishResult extraTask(@Valid @RequestBody ExtraTask input, Authentication actor)`

请求体类型：`ExtraTask`（字段见本入口类的数据结构）。

### POST /api/admin/plans/{planId}/publish

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:101`

方法签名：`PublishResult publish(@PathVariable Long planId, @RequestParam(required=false) LocalDate fromDate, @RequestParam(required=false) LocalDate throughDate)`

响应类型：`PublishResult`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/admin/schedule-failures

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:124`

方法签名：`List<FailureView> listFailures()`

响应类型：`List<FailureView>`。

### POST /api/admin/plans/{planId}/retry

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:127`

方法签名：`RetryResult retry(@PathVariable Long planId,@RequestParam LocalDate date)`

响应类型：`RetryResult`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/admin/tasks

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:142`

方法签名：`List<TaskView> listTasks(@RequestParam(required=false) LocalDate date,@RequestParam(required=false) String employeeNo,@RequestParam(required=false) String location,@RequestParam(required=false) String status)`

响应类型：`List<TaskView>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### POST /api/admin/plans/{planId}/pause

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:152`

方法签名：`PlanView pause(@PathVariable Long planId)`

响应类型：`PlanView`。

### POST /api/admin/plans/{planId}/resume

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:154`

方法签名：`PlanView resume(@PathVariable Long planId)`

响应类型：`PlanView`。

### PUT /api/admin/plans/{planId}

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:157`

方法签名：`PlanView update(@PathVariable Long planId,@Valid @RequestBody UpdatePlan input)`

请求体类型：`UpdatePlan`（字段见本入口类的数据结构）。
响应类型：`PlanView`。

### POST /api/admin/tasks/{taskId}/cancel

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:171`

方法签名：`TaskView cancel(@PathVariable Long taskId,@Valid @RequestBody CancelTask input,Authentication authentication)`

请求体类型：`CancelTask`（字段见本入口类的数据结构）。
响应类型：`TaskView`。

### POST /api/admin/tasks/{taskId}/transfer

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:180`

方法签名：`TaskView transfer(@PathVariable Long taskId, @Valid @RequestBody TransferTask input, Authentication actor)`

请求体类型：`TransferTask`（字段见本入口类的数据结构）。
响应类型：`TaskView`。

### GET /api/admin/tasks/overdue

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:213`

方法签名：`List<TaskView> overdueForAdmin(@RequestParam(defaultValue="false") boolean escalated)`

响应类型：`List<TaskView>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/tasks/mine/overdue

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:216`

方法签名：`List<TaskView> overdueMine(Authentication authentication)`

响应类型：`List<TaskView>`。

### GET /api/inspections/preload

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:219`

方法签名：`PreloadView preload(@RequestParam(required=false) LocalDate date, Authentication authentication)`

响应类型：`PreloadView`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/tasks/mine

源码位置：`backend/src/main/java/com/smartinspect/planning/PlanningController.java:240`

方法签名：`List<TaskView> mine(@RequestParam(required=false) LocalDate date, Authentication authentication)`

响应类型：`List<TaskView>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record CreatePlan(@NotBlank String name,@NotBlank String frequency,@NotEmpty Set<Integer> weekdays,Integer interval,@NotNull LocalDate validFrom,LocalDate validTo,@NotNull LocalTime windowStart,@NotNull LocalTime windowEnd,@NotBlank String assigneeEmployeeNo,@NotEmpty Set<Long> equipmentIds)`
- `record CancelTask(@NotBlank @Size(max=500) String reason)`
- `record TransferTask(@NotBlank String employeeNo,@NotBlank @Size(max=500) String reason)`
- `record ExtraTask(@NotBlank String name,@NotNull LocalDate date,@NotNull LocalTime windowStart,@NotNull LocalTime windowEnd,@NotBlank String assigneeEmployeeNo,@NotEmpty Set<Long> equipmentIds)`
- `record UpdatePlan(String name,String frequency,Set<Integer> weekdays,Integer interval,LocalDate validFrom,LocalDate validTo,LocalTime windowStart,LocalTime windowEnd,String assigneeEmployeeNo)`
- `record PlanView(Long id,String name,String frequency,int interval,String assigneeEmployeeNo,int equipmentCount,boolean active)`
- `record PlannedTask(LocalDate executeDate,String equipmentCode,String assigneeEmployeeNo,LocalTime windowStart,LocalTime windowEnd)`
- `record Preview(Long planId,List<PlannedTask> nextTasks,int taskCount,List<String> conflicts)`
- `record PublishResult(Long planId,int created,List<String> failures)`
- `record RetryResult(Long planId,LocalDate date,int created,List<FailureView> unresolvedFailures)`
- `record FailureView(Long id,Long planId,LocalDate executeDate,String equipmentCode,String reason)`
- `record TaskView(Long id,LocalDate executeDate,LocalTime windowStart,LocalTime windowEnd,String assigneeEmployeeNo,String equipmentCode,String equipmentName,String category,String location,String status,boolean systemDelayed,boolean overdue,boolean wasMissed,boolean lateSubmission,String lateReason,String canceledReason,String canceledBy,List<TaskItemView> items)`
- `record TaskItemView(Long id,String name,String standard,int sortOrder)`
- `record PreloadItem(String name,String standard,int sortOrder)`
- `record PreloadDevice(String code,String name,String category,String location,String status,String repairStatus,List<PreloadItem> inspectionItems)`
- `record PreloadRepair(String ticketNo,String deviceCode,String description,String status)`
- `record PreloadView(List<TaskView> tasks,List<PreloadDevice> devices,List<PreloadRepair> repairs,java.time.OffsetDateTime fetchedAt)`

