# API 接口清单

> 生成时间：2026-12-27
> 信息来源：代码扫描（准确性依赖注解完整性）
> 扫描范围：`backend/src/main`、`backend/pom.xml`
> 接口总数：76 个（HTTP: 76 个，Thrift: 0 个，gRPC: 0 个，Dubbo: 0 个）

## 扫描结论

- 识别到 9 个 Spring `@RestController`，全部为 HTTP REST 接口。
- `backend/src/main` 中未发现 `.proto`、`.thrift`、OpenAPI/Swagger 文件，也未发现 Thrift `Iface`、gRPC `ImplBase` 或 Dubbo 服务实现。
- 鉴权基线来自 `SecurityConfiguration`：`/api/auth/login`、`/api/auth/csrf`、`/actuator/health` 允许匿名访问；`/api/admin/**` 要求 `ROLE_ADMIN`；其余请求要求已登录。方法内部另有业务权限校验的接口在详情中标注。
- 项目未使用统一 `Result<T>` 包装；大多数接口直接返回 record、集合、`Map<String,Object>` 或二进制图片。

## 模块索引

| 序号 | 模块 | 协议 | 接口数 | 详情文件 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | 认证与账号 | HTTP REST | 11 | [auth-api.md](./auth-api.md) |
| 2 | 维修与统计 | HTTP REST | 24 | [repairs-api.md](./repairs-api.md) |
| 3 | 设备目录 | HTTP REST | 17 | [catalog-api.md](./catalog-api.md) |
| 4 | 巡检计划与任务 | HTTP REST | 15 | [planning-api.md](./planning-api.md) |
| 5 | 巡检提交与异常处置 | HTTP REST | 7 | [inspections-api.md](./inspections-api.md) |
| 6 | 演示数据 | HTTP REST | 2 | [demo-api.md](./demo-api.md) |

## 协议统计

| 协议 | 接口数 | 说明 |
| :--- | :--- | :--- |
| HTTP REST | 76 | 由 9 个 `@RestController` 暴露 |
| Thrift RPC | 0 | 未发现 `.thrift` 或 `*.Iface` 服务端实现 |
| gRPC | 0 | 未发现 `.proto` 或 `*ImplBase` 服务实现 |
| Dubbo | 0 | 未发现 `@DubboService` 或对应接口实现 |