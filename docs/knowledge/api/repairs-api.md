# 维修、通知与统计 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## MetricsQuestionController.java

入口类：`MetricsQuestionController`；类级路径：`/api/ai/metrics`。

### POST /api/ai/metrics/ask

源码位置：`backend/src/main/java/com/smartinspect/repairs/MetricsQuestionController.java:24`

方法签名：`Result ask(@Valid @RequestBody Question input, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to)`

请求体类型：`Question`（字段见本入口类的数据结构）。
响应类型：`Result`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record Question(@NotBlank @Size(max=500) String question)`
- `record Point(String label,double value)`
- `record Result(boolean answered,String answer,String from,String to,String definition,List<Point> chart)`

## NotificationController.java

入口类：`NotificationController`；类级路径：`无`。

### GET /api/notifications

源码位置：`backend/src/main/java/com/smartinspect/repairs/NotificationController.java:24`

方法签名：`List<NotificationView> notifications(Authentication actor)`

响应类型：`List<NotificationView>`。

### POST /api/notifications/{id}/read

源码位置：`backend/src/main/java/com/smartinspect/repairs/NotificationController.java:28`

方法签名：`@ResponseStatus(HttpStatus.NO_CONTENT) void markRead(@PathVariable long id,Authentication actor)`


### GET /api/notifications/preferences

源码位置：`backend/src/main/java/com/smartinspect/repairs/NotificationController.java:30`

方法签名：`List<PreferenceView> preferences(Authentication actor)`

响应类型：`List<PreferenceView>`。

### PUT /api/notifications/preferences

源码位置：`backend/src/main/java/com/smartinspect/repairs/NotificationController.java:35`

方法签名：`PreferenceView preference(@RequestBody PreferenceInput input,Authentication actor)`

请求体类型：`PreferenceInput`（字段见本入口类的数据结构）。
响应类型：`PreferenceView`。

### GET /api/notifications/templates

源码位置：`backend/src/main/java/com/smartinspect/repairs/NotificationController.java:40`

方法签名：`java.util.Map<String,String> templates()`

响应类型：`java.util.Map<String,String>`。

### POST /api/notifications/wechat/identity

源码位置：`backend/src/main/java/com/smartinspect/repairs/NotificationController.java:45`

方法签名：`@ResponseStatus(HttpStatus.NO_CONTENT) void bindWechatIdentity(@Valid @RequestBody WechatIdentityInput input,Authentication actor)`

请求体类型：`WechatIdentityInput`（字段见本入口类的数据结构）。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record NotificationView(long id,String eventType,String ticketNo,String message,OffsetDateTime createdAt,OffsetDateTime readAt)`
- `record PreferenceView(String eventType,boolean consented,OffsetDateTime updatedAt)`
- `record PreferenceInput(String eventType,boolean consented)`
- `record WechatIdentityInput(@NotBlank @Size(max=256) String code)`

## OpenRepairApiController.java

入口类：`OpenRepairApiController`；类级路径：`/api/open/v1`。

### GET /api/open/v1/repairs

源码位置：`backend/src/main/java/com/smartinspect/repairs/OpenRepairApiController.java:12`

方法签名：`List<RepairView> repairs()`

响应类型：`List<RepairView>`。

### GET /api/open/v1/reports/stats

源码位置：`backend/src/main/java/com/smartinspect/repairs/OpenRepairApiController.java:13`

方法签名：`StatsSummary stats(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to)`

响应类型：`StatsSummary`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record RepairView(String ticketNo,String equipmentCode,String description,String status,java.time.OffsetDateTime createdAt)`
- `record StatsSummary(String from,String to,int equipmentTotal,int dueTasks,int onTimeTasks,int lateTasks,int missedTasks,Double completionRate,Double onTimeRate,int newRepairs,int completedRepairs,int openRepairs)`

## RepairDispatchController.java

入口类：`RepairDispatchController`；类级路径：`无`。

### GET /api/admin/repairs

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:34`

方法签名：`List<DispatchView> all(@RequestParam(required=false) String priority,@RequestParam(required=false) String status,@RequestParam(required=false) String technician,@RequestParam(required=false) String deviceCode)`

响应类型：`List<DispatchView>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### POST /api/admin/repairs/{ticket}/service-targets

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:35`

方法签名：`DispatchView serviceTargets(@PathVariable String ticket,@Valid @RequestBody ServiceTargetsRequest request,Principal actor)`

请求体类型：`ServiceTargetsRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### GET /api/repairs/assigned

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:36`

方法签名：`List<DispatchView> assigned(Principal actor)`

响应类型：`List<DispatchView>`。

### POST /api/admin/repairs/{ticket}/assign

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:39`

方法签名：`DispatchView assign(@PathVariable String ticket,@Valid @RequestBody AssignRequest request,Principal actor)`

请求体类型：`AssignRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### POST /api/repairs/{ticket}/accept

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:40`

方法签名：`DispatchView accept(@PathVariable String ticket,@RequestBody VersionRequest request,Principal actor)`

请求体类型：`VersionRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### POST /api/repairs/{ticket}/reject

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:43`

方法签名：`DispatchView reject(@PathVariable String ticket,@Valid @RequestBody RejectRequest request,Principal actor)`

请求体类型：`RejectRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### POST /api/repairs/{ticket}/approve

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:44`

方法签名：`DispatchView approve(@PathVariable String ticket,@RequestBody VersionRequest request,Principal actor)`

请求体类型：`VersionRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### POST /api/repairs/{ticket}/rating

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:45`

方法签名：`RatingView rate(@PathVariable String ticket,@Valid @RequestBody RatingRequest request,Principal actor)`

请求体类型：`RatingRequest`（字段见本入口类的数据结构）。
响应类型：`RatingView`。

### POST /api/admin/repairs/{ticket}/approve-on-behalf

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:46`

方法签名：`DispatchView approveOnBehalf(@PathVariable String ticket,@Valid @RequestBody RejectRequest request,Principal actor)`

请求体类型：`RejectRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### POST /api/admin/repairs/{ticket}/close

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:47`

方法签名：`DispatchView close(@PathVariable String ticket,@Valid @RequestBody CloseRequest request,Principal actor)`

请求体类型：`CloseRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### POST /api/repairs/{ticket}/complete

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:48`

方法签名：`DispatchView complete(@PathVariable String ticket,@Valid @RequestBody CompleteRequest request,Principal actor)`

请求体类型：`CompleteRequest`（字段见本入口类的数据结构）。
响应类型：`DispatchView`。

### POST /api/repairs/{ticket}/complete

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:49`

方法签名：`DispatchView completeWithPhotos(@PathVariable String ticket,@RequestParam Long version,@RequestParam String cause,@RequestParam String resolution,@RequestParam String parts,@RequestParam Integer minutes,@RequestPart("photos") List<org.springframework.web.multipart.MultipartFile> photos,Principal actor)`

响应类型：`DispatchView`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### POST /api/repairs/{ticket}/work-photos

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:50`

方法签名：`java.util.Map<String,String> stagePhoto(@PathVariable String ticket,@RequestParam String uploadId,@RequestPart("photo") org.springframework.web.multipart.MultipartFile photo,Principal actor)`

响应类型：`java.util.Map<String,String>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/repairs/{ticket}/events

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:61`

方法签名：`List<EventView> events(@PathVariable String ticket,Principal actor)`

响应类型：`List<EventView>`。

### GET /api/repairs/{ticket}/work

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:62`

方法签名：`List<WorkView> work(@PathVariable String ticket,Principal actor)`

响应类型：`List<WorkView>`。

### GET /api/repairs/{ticket}/work/{workId}/photos/{index}

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:63`

方法签名：`org.springframework.http.ResponseEntity<byte[]> photo(@PathVariable String ticket,@PathVariable Long workId,@PathVariable int index,Principal actor)`

响应为二进制内容；具体内容类型按方法实现设置。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record AssignRequest(@NotBlank String technician,Long version,String reason)`
- `record ServiceTargetsRequest(@NotNull Long version,@NotBlank String priority,java.time.OffsetDateTime responseDueAt,java.time.OffsetDateTime completionDueAt)`
- `record RatingRequest(@NotNull Long version,@NotNull @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(5) Integer score,@jakarta.validation.constraints.Size(max=500) String comment)`
- `record RatingView(int score,String comment,java.time.OffsetDateTime ratedAt)`
- `record VersionRequest(Long version)`
- `record RejectRequest(@NotNull Long version,@NotBlank @Size(max=2000) String reason)`
- `record CloseRequest(@NotNull Long version,@NotBlank @Size(max=2000) String reason,@NotBlank String category,String primaryTicket)`
- `record MaterialInput(@NotBlank @Size(max=16) String kind,@NotBlank @Size(max=120) String name,@NotNull @Positive Integer quantity,@NotBlank @Size(max=20) String unit)`
- `record MaterialView(String kind,String name,int quantity,String unit)`
- `record CompleteRequest(@NotNull Long version,@NotBlank @Size(max=2000) String cause,@NotBlank @Size(max=2000) String resolution,@NotBlank @Size(max=2000) String parts,@NotNull @Positive Integer minutes,List<String> photoIds,List<@NotNull @Valid MaterialInput> materials,@Size(max=4000) String summary,@Size(max=2000) String classification)`
- `record EventView(String employeeNo,String eventType,String detail,java.time.OffsetDateTime createdAt)`
- `record WorkView(Long id,String technician,String cause,String resolution,String parts,String summary,String classification,int minutes,java.time.OffsetDateTime completedAt,int photoCount,List<MaterialView> materials)`
- `record DispatchView(String ticketNo,String deviceCode,String deviceName,String description,String status,String technician,long version,String priority,java.time.OffsetDateTime responseDueAt,java.time.OffsetDateTime completionDueAt,boolean responseOverdue,boolean completionOverdue)`

## RepairOrderController.java

入口类：`RepairOrderController`；类级路径：`/api/repairs`。

### POST /api/repairsmultipart/form-data

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:30`

方法签名：`@ResponseStatus(HttpStatus.CREATED) RepairView create(@RequestParam @NotBlank String deviceCode,@RequestParam @NotBlank @Size(max=2000) String description, @RequestPart("photo") MultipartFile photo,Authentication authentication)`

查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### POST /api/repairs/{ticketNo}/rework

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:50`

方法签名：`@ResponseStatus(HttpStatus.CREATED) RepairView rework(@PathVariable String ticketNo,@RequestBody @jakarta.validation.Valid ReworkRequest request,Authentication actor)`


### POST /api/repairsapplication/json

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:51`

方法签名：`@ResponseStatus(HttpStatus.CREATED) RepairView createWithoutPhoto(@RequestBody @jakarta.validation.Valid CreateRequest request,Authentication authentication)`


### GET /api/repairs/open-summary

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:52`

方法签名：`List<OpenSummary> openSummary(@RequestParam @NotBlank String deviceCode)`

响应类型：`List<OpenSummary>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### POST /api/repairs/{ticketNo}/follow

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:54`

方法签名：`RepairView follow(@PathVariable String ticketNo,Authentication authentication)`

响应类型：`RepairView`。

### GET /api/repairs/mine

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:55`

方法签名：`List<RepairView> mine(Authentication authentication)`

响应类型：`List<RepairView>`。

### POST /api/repairs/{ticketNo}/updates

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:59`

方法签名：`@ResponseStatus(HttpStatus.CREATED) UpdateView addUpdate(@PathVariable String ticketNo,@RequestBody @jakarta.validation.Valid UpdateRequest request,Authentication authentication)`


### GET /api/repairs/{ticketNo}/updates

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:60`

方法签名：`List<UpdateView> listUpdates(@PathVariable String ticketNo,Authentication authentication)`

响应类型：`List<UpdateView>`。

### GET /api/repairs/{ticketNo}/photo

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:61`

方法签名：`org.springframework.http.ResponseEntity<byte[]> photo(@PathVariable String ticketNo,Authentication authentication)`

响应为二进制内容；具体内容类型按方法实现设置。

### GET /api/repairs/{ticketNo}

源码位置：`backend/src/main/java/com/smartinspect/repairs/RepairOrderController.java:68`

方法签名：`RepairView detail(@PathVariable String ticketNo,Authentication authentication)`

响应类型：`RepairView`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record CreateRequest(@NotBlank String deviceCode,@NotBlank @Size(max=2000) String description)`
- `record ReworkRequest(@NotBlank @Size(max=2000) String description)`
- `record OpenSummary(String ticketNo,String description,String status)`
- `record UpdateRequest(@NotBlank @Size(max=2000) String description)`
- `record UpdateView(String employeeNo,String description,OffsetDateTime createdAt)`
- `record RepairView(String ticketNo,String deviceCode,String deviceName,String description,String status,OffsetDateTime createdAt,String relationship,long version,Integer ratingScore,String ratingComment,String originalTicketNo)`

## StatsController.java

入口类：`StatsController`；类级路径：`无`。

### GET /api/admin/stats

源码位置：`backend/src/main/java/com/smartinspect/repairs/StatsController.java:25`

方法签名：`StatsView stats(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to)`

响应类型：`StatsView`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/admin/stats/export

源码位置：`backend/src/main/java/com/smartinspect/repairs/StatsController.java:64`

方法签名：`org.springframework.http.ResponseEntity<byte[]> export(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to)`

查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。
响应为二进制内容；具体内容类型按方法实现设置。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record TaskSummary(Long id,String executeDate,String equipmentCode,String assignee,String status)`
- `record RepairSummary(String ticketNo,String deviceCode,String status,String reporter,OffsetDateTime createdAt)`
- `record StatsView(int equipmentTotal,int normal,int fault,int repairing,int disabled,Double faultRate,List<TechnicianWorkload> technicianWorkloads,String from,String to,String cutoff,int dueTasks,int onTimeTasks,int lateTasks,int missedTasks,int notSubmittedTasks,Double completionRate,Double onTimeRate,Double missedRate,int systemDelayedTasks,int overdueTasks,int completedRepairs,int closedRepairs,Double averageRepairHours,int newRepairs,List<TaskSummary> overdueDetails,List<TaskSummary> missedDetails,List<SystemDelaySummary> systemDelayDetails,List<RepairSummary> pendingAcceptanceDetails,List<RepairSummary> newAssignmentDetails,List<RepairSummary> openRepairDetails)`
- `record TechnicianWorkload(String employeeNo,int assignedRepairs,int activeRepairs,int completedRepairs)`
- `record SystemDelaySummary(Long id,String executeDate,String equipmentCode,String assignee,String status)`

