# Webhook 集成 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## WebhookController.java

入口类：`WebhookController`；类级路径：`/api/org/webhooks`。

### GET /api/org/webhooks

源码位置：`backend/src/main/java/com/smartinspect/integrations/WebhookController.java:23`

方法签名：`List<SubscriptionView> list()`

响应类型：`List<SubscriptionView>`。

### POST /api/org/webhooks

源码位置：`backend/src/main/java/com/smartinspect/integrations/WebhookController.java:24`

方法签名：`@ResponseStatus(HttpStatus.CREATED) SubscriptionView create(@Valid @RequestBody CreateRequest input,Authentication actor)`

请求体类型：`CreateRequest`（字段见本入口类的数据结构）。

### DELETE /api/org/webhooks/{id}

源码位置：`backend/src/main/java/com/smartinspect/integrations/WebhookController.java:25`

方法签名：`@ResponseStatus(HttpStatus.NO_CONTENT) void disable(@PathVariable long id)`


### GET /api/org/webhooks/deliveries

源码位置：`backend/src/main/java/com/smartinspect/integrations/WebhookController.java:26`

方法签名：`List<DeliveryView> deliveries()`

响应类型：`List<DeliveryView>`。

### POST /api/org/webhooks/deliveries/{id}/retry

源码位置：`backend/src/main/java/com/smartinspect/integrations/WebhookController.java:27`

方法签名：`DeliveryView retry(@PathVariable long id)`

响应类型：`DeliveryView`。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record CreateRequest(@NotBlank @Size(max=100) String label,@NotBlank String provider,@NotBlank @Size(max=2000) String url,@NotBlank @Size(max=500) String secret,@NotEmpty List<@NotBlank String> eventTypes)`
- `record SubscriptionView(long id,String label,String provider,String url,List<String> eventTypes,boolean active,java.time.OffsetDateTime createdAt)`
- `record DeliveryView(long id,long subscriptionId,String eventType,String status,int attempts,Integer lastHttpStatus,String lastError,java.time.OffsetDateTime createdAt,java.time.OffsetDateTime lastAttemptAt,java.time.OffsetDateTime deliveredAt,java.time.OffsetDateTime nextAttemptAt)`

