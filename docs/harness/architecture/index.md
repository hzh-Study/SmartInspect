# 架构约束

## 架构风格与部署

后端为单 Maven 模块的 Spring Boot 模块化单体，业务 API 进程通过 HTTP REST 服务于微信小程序、Web 管理端和获授权的开放 API 客户端。Compose 定义 PostgreSQL、SeaweedFS、API、管理端和小程序构建服务；API 是唯一业务后端进程。未发现多业务服务集群或独立调度器证据。部署配置存在不等于容器环境已验收。

## 模块与包结构

按业务域组织，核心包为 `auth`（账号、权限与组织）、`catalog`（设备与检查项）、`planning`（计划与任务）、`inspections`（巡检提交）、`repairs`（报修维修）、`integrations`（外部集成）、`ai`（AI 辅助）和 `demo`（演示数据）。域内常见 Controller、JPA Entity 和 Repository；不假设统一 DDD 分层或 CQRS。

## 通信与端口

客户端通过 HTTP REST 访问 API，默认 API 端口 8081。后端通过 AWS SDK S3 兼容接口访问 SeaweedFS（Compose 宿主端口 8333）；未发现内部 RPC 或消息队列依赖。Webhook、微信和 AI 是可选外部集成。不得将这些当前配置扩展为未经确认的硬性协议要求。

## 数据源与边界

当前为单 PostgreSQL 数据源，无多数据源或分库路由证据。Flyway 管理迁移，Hibernate 使用 schema 校验。租户隔离采用企业字段与 PostgreSQL RLS。服务负责组织权限、设备、计划任务、巡检记录和维修工单等领域数据；不负责对象存储内容本身、微信投递服务、AI 模型或 webhook 接收方。业务职责详情见 [服务边界](../../knowledge/service-boundary.md)。

## 技术栈

- Java 21、Spring Boot 4.2.1、Spring MVC。
- Spring Data JPA / Hibernate；部分持久化路径使用 JdbcTemplate。
- PostgreSQL 17（Compose），Flyway 迁移 V1–V79。
- AWS SDK S3 2.61.7、SeaweedFS 3.60。
- Maven 3.9.9 用于镜像构建；Maven Wrapper 未在扫描范围确认。

依赖版本以 [架构扫描记录](../../knowledge/architecture.md) 和构建声明为准。未发现 Redis、MQ、Feign 或 gRPC 组件。并发写入现状包含悲观锁、部分实体乐观锁及数据库唯一约束；按具体需求核对，不将实现现状扩大成额外通用规则。
