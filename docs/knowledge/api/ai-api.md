# AI 助手与识别 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## AiAssistantController.java

入口类：`AiAssistantController`；类级路径：`/api/ai`。

### POST /api/ai/knowledge/ask

源码位置：`backend/src/main/java/com/smartinspect/ai/AiAssistantController.java:28`

方法签名：`Answer ask(@Valid @RequestBody Question input,Authentication actor)`

请求体类型：`Question`（字段见本入口类的数据结构）。
响应类型：`Answer`。

### POST /api/ai/diagnose

源码位置：`backend/src/main/java/com/smartinspect/ai/AiAssistantController.java:33`

方法签名：`Answer diagnose(@Valid @RequestBody Diagnosis input,Authentication actor)`

请求体类型：`Diagnosis`（字段见本入口类的数据结构）。
响应类型：`Answer`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record Question(@NotBlank @Size(max=1000) String question)`
- `record Diagnosis(@NotBlank @Size(max=64) String deviceCode,@NotBlank @Size(max=2000) String description)`
- `record Source(long id,String title,String type,String excerpt)`
- `record Answer(boolean generated,String answer,List<Source> citations,String provider)`

## AiVisionController.java

入口类：`AiVisionController`；类级路径：`/api/ai/vision`。

### POST /api/ai/vision

源码位置：`backend/src/main/java/com/smartinspect/ai/AiVisionController.java:28`

方法签名：`@ResponseStatus(HttpStatus.CREATED) VisionView inspect(@RequestParam @NotBlank @Size(max=100) String requestId,@RequestParam(defaultValue="") @Size(max=1000) String question,@RequestPart("image") MultipartFile image,Authentication actor)`

查询/表单参数：见方法签名中的注解、参数名及类型；未注解身份参数不作为客户端字段。

### GET /api/ai/vision/{id}

源码位置：`backend/src/main/java/com/smartinspect/ai/AiVisionController.java:42`

方法签名：`VisionView get(@PathVariable long id,Authentication actor)`

响应类型：`VisionView`。

### GET /api/ai/vision/{id}/original

源码位置：`backend/src/main/java/com/smartinspect/ai/AiVisionController.java:43`

方法签名：`ResponseEntity<byte[]> original(@PathVariable long id,Authentication actor)`

响应为二进制内容；具体内容类型按方法实现设置。

### POST /api/ai/vision/{id}/review

源码位置：`backend/src/main/java/com/smartinspect/ai/AiVisionController.java:44`

方法签名：`VisionView review(@PathVariable long id,@RequestBody @jakarta.validation.Valid ReviewInput input,Authentication actor)`

响应类型：`VisionView`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record Existing(long id,String digest,String modelResult,String question)`
- `record FileRef(String key,String type)`
- `record VisionView(long id,String requestId,String question,String modelResult,String model,String reviewState,String confirmedObservations,String originalUrl,OffsetDateTime createdAt,OffsetDateTime reviewedAt)`
- `record ReviewInput(@NotBlank String decision,@Size(max=4000) String observations)`

## AiWorkAssistantController.java

入口类：`AiWorkAssistantController`；类级路径：`/api/ai/work-orders`。

### POST /api/ai/work-orders/{ticket}/draft

源码位置：`backend/src/main/java/com/smartinspect/ai/AiWorkAssistantController.java:35`

方法签名：`DraftView draft(@PathVariable String ticket, @Valid @RequestBody DraftRequest input, Authentication actor)`

请求体类型：`DraftRequest`（字段见本入口类的数据结构）。
响应类型：`DraftView`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record DraftRequest(@NotBlank String kind, @NotBlank @Size(max=2000) String cause, @NotBlank @Size(max=2000) String resolution, @NotBlank @Size(max=2000) String parts)`
- `record DraftView(boolean generated, String message, String draft, String provider)`

