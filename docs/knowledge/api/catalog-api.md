# 设备目录与知识库 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## CatalogController.java

入口类：`CatalogController`；类级路径：`无`。

### GET /api/admin/locations

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:33`

方法签名：`List<LocationView> locations(org.springframework.security.core.Authentication actor)`

响应类型：`List<LocationView>`。

### POST /api/admin/locations

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:35`

方法签名：`@ResponseStatus(HttpStatus.CREATED) LocationView createLocation(@Valid @RequestBody CreateLocation input, org.springframework.security.core.Authentication actor)`

请求体类型：`CreateLocation`（字段见本入口类的数据结构）。

### GET /api/admin/categories

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:46`

方法签名：`List<CategoryView> categories()`

响应类型：`List<CategoryView>`。

### POST /api/admin/categories

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:48`

方法签名：`@ResponseStatus(HttpStatus.CREATED) CategoryView createCategory(@Valid @RequestBody CreateCategory input, org.springframework.security.core.Authentication actor)`

请求体类型：`CreateCategory`（字段见本入口类的数据结构）。

### GET /api/admin/equipment

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:54`

方法签名：`List<EquipmentView> equipment()`

响应类型：`List<EquipmentView>`。

### GET /api/admin/equipment/search

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:56`

方法签名：`List<EquipmentView> searchEquipment(@RequestParam(required=false) String q,@RequestParam(required=false) Long categoryId,@RequestParam(required=false) Long locationId,@RequestParam(required=false) String status,@RequestParam(required=false) String ownerEmployeeNo, org.springframework.security.core.Authentication actor)`

响应类型：`List<EquipmentView>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/admin/equipment/{equipmentId}/label

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:72`

方法签名：`LabelView label(@PathVariable Long equipmentId)`

响应类型：`LabelView`。

### DELETE /api/admin/categories/{categoryId}

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:78`

方法签名：`java.util.Map<String,Object> deleteCategory(@PathVariable Long categoryId)`

响应类型：`java.util.Map<String,Object>`。

### DELETE /api/admin/locations/{locationId}

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:84`

方法签名：`java.util.Map<String,Object> deleteLocation(@PathVariable Long locationId, org.springframework.security.core.Authentication actor)`

响应类型：`java.util.Map<String,Object>`。

### POST /api/admin/equipment

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:94`

方法签名：`@ResponseStatus(HttpStatus.CREATED) EquipmentView createEquipment(@Valid @RequestBody CreateEquipment input, org.springframework.security.core.Authentication actor)`

请求体类型：`CreateEquipment`（字段见本入口类的数据结构）。

### GET /api/admin/equipment/{equipmentId}/disable-impact

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:104`

方法签名：`DisableImpact disableImpact(@PathVariable Long equipmentId)`

响应类型：`DisableImpact`。

### POST /api/admin/equipment/{equipmentId}/disable

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:115`

方法签名：`EquipmentView disable(@PathVariable Long equipmentId,@Valid @RequestBody DisableEquipment input,java.security.Principal actor)`

请求体类型：`DisableEquipment`（字段见本入口类的数据结构）。
响应类型：`EquipmentView`。

### POST /api/admin/equipment/{equipmentId}/enable

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:129`

方法签名：`EquipmentView enable(@PathVariable Long equipmentId,java.security.Principal actor)`

响应类型：`EquipmentView`。

### POST /api/admin/equipment/{equipmentId}/archive

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:138`

方法签名：`EquipmentView archive(@PathVariable Long equipmentId,java.security.Principal actor)`

响应类型：`EquipmentView`。

### POST /api/admin/equipment/{equipmentId}/scrap

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:150`

方法签名：`EquipmentView scrap(@PathVariable Long equipmentId,@Valid @RequestBody DisableEquipment input,java.security.Principal actor)`

请求体类型：`DisableEquipment`（字段见本入口类的数据结构）。
响应类型：`EquipmentView`。

### GET /api/admin/equipment/{equipmentId}/status-history

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:160`

方法签名：`List<StatusEvent> statusHistory(@PathVariable Long equipmentId)`

响应类型：`List<StatusEvent>`。

### GET /api/admin/equipment/{equipmentId}/warranty

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:164`

方法签名：`WarrantyView warranty(@PathVariable Long equipmentId)`

响应类型：`WarrantyView`。

### PUT /api/admin/equipment/{equipmentId}/warranty

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:166`

方法签名：`WarrantyView updateWarranty(@PathVariable Long equipmentId,@Valid @RequestBody WarrantyInput input)`

请求体类型：`WarrantyInput`（字段见本入口类的数据结构）。
响应类型：`WarrantyView`。

### POST /api/admin/equipment/{equipmentId}/attachments

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:171`

方法签名：`@ResponseStatus(HttpStatus.CREATED) AttachmentView uploadAttachment(@PathVariable Long equipmentId,@RequestParam String kind,@RequestPart("file") org.springframework.web.multipart.MultipartFile file,java.security.Principal actor) throws java.io.IOException`

查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/admin/equipment/{equipmentId}/attachments

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:180`

方法签名：`List<AttachmentView> attachments(@PathVariable Long equipmentId)`

响应类型：`List<AttachmentView>`。

### GET /api/admin/equipment/{equipmentId}/attachments/{attachmentId}

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:182`

方法签名：`org.springframework.http.ResponseEntity<byte[]> attachment(@PathVariable Long equipmentId,@PathVariable Long attachmentId)`

响应为二进制内容；具体内容类型按方法实现设置。

### GET /api/admin/equipment/{equipmentId}/inspection-items

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:186`

方法签名：`List<InspectionItemView> inspectionItems(@PathVariable Long equipmentId)`

响应类型：`List<InspectionItemView>`。

### POST /api/admin/equipment/{equipmentId}/inspection-items

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:191`

方法签名：`@ResponseStatus(HttpStatus.CREATED) InspectionItemView createInspectionItem(@PathVariable Long equipmentId, @Valid @RequestBody CreateInspectionItem input)`

请求体类型：`CreateInspectionItem`（字段见本入口类的数据结构）。

### GET /api/equipment/lookup

源码位置：`backend/src/main/java/com/smartinspect/catalog/CatalogController.java:197`

方法签名：`DeviceCard lookup(@RequestParam @NotBlank String code)`

响应类型：`DeviceCard`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record StatusEvent(String previousStatus,String newStatus,String actor,String reason,java.time.OffsetDateTime createdAt)`
- `record WarrantyInput(@Size(max=160) String provider,java.time.LocalDate expiresOn,@Size(max=1000) String notes)`
- `record WarrantyView(String provider,java.time.LocalDate expiresOn,String notes)`
- `record AttachmentView(long id,String kind,String name,String uploadedBy,java.time.OffsetDateTime uploadedAt)`
- `record CreateLocation(@NotBlank @Size(max = 120) String name, Long parentId)`
- `record LocationView(Long id, String name, Long parentId, String parentName)`
- `record CreateCategory(@NotBlank @Size(max = 100) String name)`
- `record CategoryView(Long id, String name)`
- `record CreateEquipment(@NotBlank @Size(max = 64) String code, @NotBlank @Size(max = 160) String name, @NotNull Long categoryId, @NotNull Long locationId,@NotBlank @Size(max=64) String ownerEmployeeNo)`
- `record EquipmentView(Long id, String code, String name, String category, String location, String status, String repairStatus,String ownerEmployeeNo)`
- `record DisableEquipment(@NotBlank @Size(max=1000) String reason)`
- `record TaskImpact(Long id, java.time.LocalDate executeDate, java.time.LocalTime windowEnd, String status)`
- `record DisableImpact(List<TaskImpact> futureTasks,List<TaskImpact> overdueTasks,List<String> openRepairTickets)`
- `record LabelView(String code,String name,String category,String location,String qrPayload)`
- `record CreateInspectionItem(@NotBlank @Size(max = 160) String name, @NotBlank @Size(max = 500) String standard, int sortOrder)`
- `record InspectionItemView(Long id, String name, String standard, int sortOrder)`
- `record DeviceCard(String code, String name, String category, String location, String status, String repairStatus,List<InspectionItemView> inspectionItems)`

## KnowledgeController.java

入口类：`KnowledgeController`；类级路径：`/api/admin/knowledge`。

### GET /api/admin/knowledge

源码位置：`backend/src/main/java/com/smartinspect/catalog/KnowledgeController.java:25`

方法签名：`java.util.List<ArticleView> search(@RequestParam(required=false) String q,@RequestParam(required=false) String type, @RequestParam(required=false) Long categoryId,@RequestParam(defaultValue="false") boolean includeInactive,Authentication actor)`

响应类型：`java.util.List<ArticleView>`。
查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### POST /api/admin/knowledge

源码位置：`backend/src/main/java/com/smartinspect/catalog/KnowledgeController.java:39`

方法签名：`@ResponseStatus(HttpStatus.CREATED) ArticleView create(@Valid @RequestBody ArticleInput input,Authentication actor)`

请求体类型：`ArticleInput`（字段见本入口类的数据结构）。

### PUT /api/admin/knowledge/{id}

源码位置：`backend/src/main/java/com/smartinspect/catalog/KnowledgeController.java:46`

方法签名：`ArticleView update(@PathVariable Long id,@Valid @RequestBody ArticleInput input,Authentication actor)`

请求体类型：`ArticleInput`（字段见本入口类的数据结构）。
响应类型：`ArticleView`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record ArticleInput(@NotBlank @Size(max=20) String type,Long categoryId,@NotBlank @Size(max=200) String title,@Size(max=500) String keywords,@NotBlank @Size(max=12000) String content,boolean active)`
- `record ArticleView(Long id,String type,Long categoryId,String category,String title,String keywords,String content,boolean active,String createdBy,OffsetDateTime updatedAt)`

## OpenApiController.java

入口类：`OpenApiController`；类级路径：`/api/open/v1`。

### GET /api/open/v1/equipment

源码位置：`backend/src/main/java/com/smartinspect/catalog/OpenApiController.java:13`

方法签名：`List<DeviceView> equipment()`

响应类型：`List<DeviceView>`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record DeviceView(String code,String name,String category,String location,String status)`

