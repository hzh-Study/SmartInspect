# 巡检提交 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## InspectionSubmissionController.java

入口类：`InspectionSubmissionController`；类级路径：`无`。

### POST /api/tasks/{taskId}/submit

源码位置：`backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:36`

方法签名：`@ResponseStatus(HttpStatus.CREATED) SubmissionView submit(@PathVariable Long taskId,@Valid @RequestBody SubmitInspection input,Authentication authentication)`

请求体类型：`SubmitInspection`（字段见本入口类的数据结构）。

### POST /api/tasks/{taskId}/photos

源码位置：`backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:81`

方法签名：`java.util.Map<String,String> stagePhoto(@PathVariable Long taskId,@RequestParam String uploadId,@RequestPart("photo") org.springframework.web.multipart.MultipartFile photo,Authentication authentication)`

响应类型：`java.util.Map<String,String>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/inspections/submissions/{submissionId}/photos/{index}

源码位置：`backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:90`

方法签名：`org.springframework.http.ResponseEntity<byte[]> submissionPhoto(@PathVariable Long submissionId,@PathVariable int index,Authentication authentication)`

响应为二进制内容；具体内容类型按方法实现设置。

### GET /api/equipment/{code}/history

源码位置：`backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:98`

方法签名：`List<SubmissionView> history(@PathVariable String code,Authentication authentication)`

响应类型：`List<SubmissionView>`。

### GET /api/admin/inspections/deferred

源码位置：`backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:101`

方法签名：`List<DeferredView> deferred()`

响应类型：`List<DeferredView>`。

### GET /api/inspections/mine/deferred

源码位置：`backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:102`

方法签名：`List<DeferredView> myDeferred(Authentication authentication)`

响应类型：`List<DeferredView>`。

### POST /api/inspections/items/{itemId}/follow-up

源码位置：`backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:105`

方法签名：`@ResponseStatus(HttpStatus.CREATED) FollowupView followUp(@PathVariable Long itemId,@Valid @RequestBody FollowupInput input,Authentication authentication)`

请求体类型：`FollowupInput`（字段见本入口类的数据结构）。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record DeferredView(Long taskItemId,String deviceCode,String employeeNo,String description,String decisionReason,boolean followedUp)`
- `record FollowupInput(@NotBlank String decision,String ticketNo)`
- `record FollowupView(String decision,String ticketNo)`
- `record SubmitInspection(@NotEmpty List<@Valid ResultItemInput> items,@Size(max=500) String lateReason,@Size(max=64) String verifiedDeviceCode,String verificationMethod,@Size(max=500) String manualReason,@Size(max=100) String clientSubmissionId,List<String> photoIds,Boolean offlineSync,Boolean confirmNewRepair)`
- `record ResultItemInput(@NotNull Long itemId,@NotBlank String outcome,@Size(max=1000) String description,String decision,@Size(max=1000) String decisionReason,@Size(max=100) String repairGroup,@Size(max=40) String ticketNo)`
- `record SubmissionView(Long id,Long taskId,String employeeNo,OffsetDateTime submittedAt,String verificationMethod,String manualReason,List<SubmissionItemView> items)`
- `record SubmissionItemView(Long taskItemId,String name,String standard,String outcome,String description,String decision,String decisionReason,String ticketNo)`

