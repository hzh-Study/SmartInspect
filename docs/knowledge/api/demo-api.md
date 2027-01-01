# 演示数据 API 文档

> 协议：HTTP REST
> 信息来源：代码扫描；以下内容来自入口控制器方法映射、签名和入口类定义的 record。
> 鉴权：项目通过全局 Spring Security 配置控制；方法签名中的 `Authentication` / `Principal` 表示读取当前身份，未出现时此处不推断匿名或鉴权状态。

## DemoDataController.java

入口类：`DemoDataController`；类级路径：`/api/admin/demo`。

### POST /api/admin/demo/seed

源码位置：`backend/src/main/java/com/smartinspect/demo/DemoDataController.java:44`

方法签名：`@Transactional Map<String,Object> seed()`


### POST /api/admin/demo/reset

源码位置：`backend/src/main/java/com/smartinspect/demo/DemoDataController.java:60`

方法签名：`@Transactional Map<String,Object> reset(@RequestBody ResetInput input)`

请求体类型：`ResetInput`（字段见本入口类的数据结构）。

### 本入口类的数据结构

以下字段为源码 record 组件；未补写源码未提供的语义。

- `record ResetInput(String confirm)`

