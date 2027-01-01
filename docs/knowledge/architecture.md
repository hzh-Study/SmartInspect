# 技术栈与架构全景

> 生成时间：2027-01-01
>
> 扫描范围：后端 Maven 构建文件、`backend/src/**`、后端 Dockerfile、根目录 Docker Compose、README、GitHub Actions 工作流和 `docs/knowledge/**`。前端版本信息沿用既有文档，未重新扫描前端业务代码。

## 1. 技术栈总览

| 维度 | 技术选型 | 版本 | 说明 |
| :--- | :--- | :--- | :--- |
| 语言 | Java | 21 | `backend/pom.xml` 的 `java.version` |
| 构建 | Maven | 3.9.9（镜像构建） | Maven Wrapper 未在本扫描范围确认；Dockerfile 使用 Maven 3.9.9 |
| 应用框架 | Spring Boot | 4.2.1 | 父 POM 版本 |
| Web | Spring Web MVC | 父 POM 管理 | `spring-boot-starter-webmvc` |
| 数据访问 | Spring Data JPA / Hibernate | 父 POM 管理 | `spring-boot-starter-data-jpa`，启动时校验 schema |
| 数据库 | PostgreSQL | 17（Compose） | JDBC 驱动为运行时依赖 |
| 数据库迁移 | Flyway | 父 POM 管理 | PostgreSQL 扩展；当前迁移文件 V1-V79 |
| 安全 | Spring Security | 父 POM 管理 | HTTP session、CSRF、密码哈希和请求授权 |
| 校验 | Jakarta Bean Validation | 父 POM 管理 | `spring-boot-starter-validation` |
| 对象存储 | AWS SDK S3 / SeaweedFS | AWS SDK BOM 2.61.7；SeaweedFS 3.60 | 通过 S3 兼容接口访问 |
| 测试 | Spring Boot Test、Web MVC Test、Security Test | 父 POM 管理 | 测试依赖在 POM 中声明；后端有 17 个测试源码文件 |
| 管理端客户端 | Vue / Element Plus / Vite | Vue 3.5.25；Element Plus 2.11.8；Vite 7.2.2 | 保留既有扫描记录；客户端详情见前端扫描产物 |
| 小程序客户端 | uni-app / Vue / Vite | uni-app 3.0.0-alpha-5040120261223001；Vue 3.5.24；Vite 5.2.8 | 保留既有扫描记录；客户端详情见前端扫描产物 |

未从依赖中发现 Redis、消息队列、搜索引擎、Feign/gRPC 等组件；没有据此推断额外的缓存或服务通信设施。

## 2. 架构设计

### 2.1 整体架构

后端是单 Maven 模块的 Spring Boot 模块化单体，入口为 `SmartInspectApplication`。代码按业务域包组织：`auth`（账号、权限及组织）、`catalog`（设备与检查项）、`planning`（计划与任务）、`inspections`（巡检提交）、`repairs`（报修维修）、`integrations`（外部集成）、`ai`（AI 辅助）和 `demo`（演示数据）。数据库和文件分别由 PostgreSQL、S3 兼容对象存储提供。

Compose 定义 `db`、`seaweedfs`、`api`、`admin` 和带 profile 的 `mp-build` 服务。只有 `api` 是业务后端进程；这不是多个业务微服务。项目上下文将目标描述为“Spring Boot 模块化单体”。

### 2.2 代码分层

代码以业务域包为主，域内常见 Controller、JPA Entity 和 Repository。Controller 暴露 REST 接口并承担部分事务及业务编排，Repository 使用 Spring Data JPA，另有少量独立 Service 类；未见统一的 DDD 分层或 CQRS 结构。

并发保护包含 Repository 上的悲观写锁、维修工单实体的 `@Version` 乐观锁及数据库唯一约束。应用启用 JPA schema 校验（`ddl-auto=validate`），Flyway 在启动时执行迁移。

### 2.3 服务通信和存储

客户端通过 HTTP REST API 访问后端。后端以 AWS SDK S3 客户端访问 SeaweedFS；没有发现内部 RPC 或消息队列依赖。数据库访问由 Spring Data JPA 完成，迁移脚本位于 `backend/src/main/resources/db/migration/`。

### 2.4 巡检提交和调度

项目确认的业务约束是：巡检员决定是否报修，记录异常不会自动报修；任务预加载后可离线巡检；联网后可重试且同次提交应去重。实现中提交携带 `clientSubmissionId`，按员工和提交标识查找既有提交，迁移 V25 为非空标识建立部分唯一索引。任务、巡检提交项和维修工单等 Repository 还使用悲观锁，维修工单有乐观版本字段。

`@EnableScheduling` 启用进程内调度。计划任务在应用就绪时补跑，并通过 Asia/Shanghai 时区的每日 cron 生成当日任务；另有 Webhook、微信通知和维修时限通知的定时处理。调度随 API 实例运行，未发现 Quartz 或独立分布式调度器依赖。

### 2.5 安全与配置

Spring Security 配置默认保护 API，显式放行登录、CSRF 获取、平台登录、试用注册和健康检查路径；启用 CSRF。数据库连接、API 端口、S3 存储以及 AI、微信和 Webhook 集成配置由环境变量覆盖。默认 API 端口为 8081，上传文件上限为 8 MB、请求上限为 10 MB。

## 3. 工程规范

| 规范项 | 工具 | 配置文件 | 说明 |
| :--- | :--- | :--- | :--- |
| 构建与打包 | Maven / Spring Boot Maven Plugin | `backend/pom.xml` | 单模块构建 |
| 数据库迁移 | Flyway | `backend/src/main/resources/db/migration/` | V1-V79 SQL 迁移；应用配置启用 Flyway |
| 测试 | Spring Boot Test、JUnit 5 等 | `backend/src/test/java/`、`backend/pom.xml` | 存在 17 个 Java 测试文件；测试依赖已声明 |
| 容器构建 | Docker 多阶段构建 | `backend/Dockerfile` | Maven 3.9.9 + Temurin 21 构建，Temurin 21 JRE 运行 |
| 本地/演示编排 | Docker Compose | `docker-compose.yml` | PostgreSQL、SeaweedFS、API、管理端及小程序构建服务 |
| CI/CD | 未发现 GitHub Actions 工作流文件 | `.github/workflows/` | 本次检查该目录未列出工作流文件 |
| 代码规范 | 未发现后端 Checkstyle / SpotBugs 配置 | - | 本次扫描未见相应工具配置 |
| 覆盖率 | 未发现 JaCoCo 配置 | `backend/pom.xml` | POM 未声明覆盖率插件 |

项目知识库记录最近一次后端本地全量验证为 17 个测试类、96 项测试通过；该记录注明使用隔离 PostgreSQL 17.12 测试库，并覆盖 Flyway checksum 校验。容器构建及重建仍列为待验证事项，因此 Compose/Docker 配置的存在不代表部署环境已验收。

## 4. 端口、环境与部署

| 组件 | 默认端口/地址 | 来源 |
| :--- | :--- | :--- |
| API | 8081 | `SMARTINSPECT_API_PORT` 默认值；Compose 映射到容器 8081 |
| PostgreSQL | 宿主 `127.0.0.1:55432` → 容器 5432 | Compose |
| SeaweedFS S3 | 宿主 `127.0.0.1:8333` | Compose |
| 管理端容器 | 80；宿主默认 8080 | Compose |
| 小程序构建 API 地址 | `http://localhost:8081` | Compose 的 `VITE_API_BASE_URL` 默认值 |

后端关键配置变量包括 `SMARTINSPECT_DB_URL`、`SMARTINSPECT_DB_USERNAME`、`SMARTINSPECT_DB_PASSWORD`、`SMARTINSPECT_API_PORT`、`SMARTINSPECT_S3_ENDPOINT`、`SMARTINSPECT_S3_ACCESS_KEY`、`SMARTINSPECT_S3_SECRET_KEY` 和 `SMARTINSPECT_S3_BUCKET`。集成项还使用 `SMARTINSPECT_AI_*`、`SMARTINSPECT_WECHAT_*`、`SMARTINSPECT_WEBHOOK_ENCRYPTION_KEY` 等变量。

本地无需 Docker 也可运行后端，需自行提供 PostgreSQL 和兼容 S3 的对象存储；容器演示命令及待验收事项见 `docs/knowledge/project-context.md` 与 `docs/local-startup.md`。

## 5. 主要证据路径

- `backend/pom.xml`：Java、Spring Boot、依赖及测试框架声明。
- `backend/src/main/resources/application.properties`：数据库、Flyway、端口、上传限制、对象存储和外部集成配置。
- `backend/src/main/java/com/smartinspect/SmartInspectApplication.java`：应用入口及调度启用。
- `backend/src/main/java/com/smartinspect/SecurityConfiguration.java`：会话安全、CSRF 与路径授权。
- `backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java` 与 `backend/src/main/resources/db/migration/V25__inspection_idempotency_photos.sql`：巡检提交幂等实现及数据库约束。
- `backend/src/main/java/com/smartinspect/planning/ScheduleRunner.java`：计划任务调度。
- `backend/Dockerfile`、`docker-compose.yml`：镜像构建与服务编排。
- `docs/knowledge/project-context.md`：已确认需求、架构目标、测试记录及待完成验收项。
