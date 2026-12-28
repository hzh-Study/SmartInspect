# 技术栈与架构全景

> 生成时间：2026-12-27
>
> 扫描范围：`backend/pom.xml`、`backend/src/main`、`backend/Dockerfile`、`docker-compose.yml`、
> `admin-web/package.json`、`mini-program/package.json`。本文只记录本次范围内可验证的事实；
> 前端详细架构由 `scan-frontend-meta` 负责，CI 配置、测试源码和数据库运行态不在本次读取范围。

## 1. 技术栈总览

| 维度 | 技术选型 | 版本 | 说明 |
| :--- | :--- | :--- | :--- |
| 语言 | Java | 21 | `pom.xml` 的 `java.version` |
| 构建 | Maven | 3.9.9 | Docker 构建阶段使用 `maven:3.9.9-eclipse-temurin-21` |
| 应用框架 | Spring Boot | 4.2.1 | 父 POM 版本 |
| Web | Spring Web MVC | 父 POM 管理 | `spring-boot-starter-webmvc` |
| 数据访问 | Spring Data JPA / Hibernate | 父 POM 管理 | `spring-boot-starter-data-jpa`，`ddl-auto=validate` |
| 数据库 | PostgreSQL | 17 | Compose 使用 `postgres:17-alpine` |
| 数据库迁移 | Flyway | 父 POM 管理 | `spring-boot-starter-flyway`，迁移目录含 V1-V25 |
| 安全 | Spring Security | 父 POM 管理 | 会话安全上下文、CSRF、BCrypt、角色授权 |
| 对象存储 | AWS SDK S3 / SeaweedFS | AWS SDK BOM 2.61.7；SeaweedFS 3.60 | S3 兼容接口保存巡检和维修照片 |
| 调度 | Spring Scheduling | 父 POM 管理 | 应用内定时任务，非分布式调度 |
| 测试依赖 | Spring Boot Test / Web MVC Test / Security Test | 父 POM 管理 | 仅能确认依赖声明；测试源码不在本次读取范围 |
| 管理端客户端 | Vue / Element Plus / Vite | Vue 3.5.25；Element Plus 2.11.8；Vite 7.2.2 | 来自 `admin-web/package.json`，详细前端扫描另属 `scan-frontend-meta` |
| 小程序客户端 | uni-app / Vue / Vite | uni-app 3.0.0-alpha-5040120261223001；Vue 3.5.24；Vite 5.2.8 | 来自 `mini-program/package.json`，详细前端扫描另属 `scan-frontend-meta` |

## 2. 架构设计

### 2.1 整体架构

当前后端是**单体、单 Maven 模块的模块化 Spring Boot 应用**。`pom.xml` 没有声明多模块，
应用入口只有一个 `SmartInspectApplication`。代码按业务包划分：

| 包 | 职责 |
| :--- | :--- |
| `auth` | 账号、角色、登录、密码、管理员初始化、账号审计和管理员保护锁 |
| `catalog` | 位置、设备分类、设备、检查项和设备状态 |
| `planning` | 巡检计划、任务快照、计划生成、失败记录和预加载数据 |
| `inspections` | 巡检提交、异常处置、照片暂存/复用、离线幂等和后续报修关联 |
| `repairs` | 报修、派单、接单、验收、维修记录、事件、关注人和对象存储 |
| `demo` | 演示数据播种与带确认标识的演示重置 |

运行形态是“管理端 + 小程序 + 一个 API 进程 + PostgreSQL + S3 兼容存储”的组合，
不是微服务拆分。Compose 中的 `admin` 和 `mp-build` 是客户端构建/服务单元，
`api` 才是业务后端进程。

### 2.2 代码分层

主要采用**Controller + Entity + Repository 的轻量三层结构**：

- `@RestController` 直接接收请求、执行业务校验并返回 record 视图；
- JPA `@Entity` 承载状态和状态迁移方法；
- `JpaRepository` 及少量 `@Query` 负责持久化查询；
- `RepairHandoverService` 和 `PrivateObjectStorage` 是有限的服务层，
  没有统一的 application/domain/infrastructure 分层，也没有 CQRS 或事件溯源实现。

事务边界多数放在 Controller 或 Service 的 `@Transactional` 上。并发控制同时使用：

- `InspectionTaskRepository`、`SubmissionItemRepository`、`RepairOrderRepository`
  和 `AdministratorGuardRepository` 的 `PESSIMISTIC_WRITE`；
- `RepairOrder` 的 `@Version` 乐观锁；
- 数据库唯一约束，例如任务的计划/设备/日期唯一、提交的 `client_submission_id` 唯一。

### 2.3 服务间通信

业务服务间没有 Feign、gRPC、Dubbo、消息队列或 RPC 依赖；客户端通过 REST/JSON
访问 `/api/**`。对象存储通过 AWS SDK 的 S3 客户端访问，服务端保存 `object_key`，
读取时由后端代理返回图片字节。Compose 中 API 与 PostgreSQL、SeaweedFS 之间使用
服务名网络通信，API 端口映射为 8081。

### 2.4 领域数据流

1. `planning` 按计划生成任务，并将检查项复制为 `TaskItemSnapshot`；
2. 小程序通过 `/api/inspections/preload` 预加载当天任务、设备检查项和未关闭工单；
3. `inspections` 校验设备核对方式、检查项完整性、异常处置和时间窗口后创建提交；
4. `REPORT` 按异常分组创建维修工单，`LINK` 关联已有工单，`DEFER` 保留后续处置；
5. `repairs` 完成派单、接单、维修记录、验收、关闭和事件留痕；
6. 照片先写入 S3 兼容存储，再以 upload id、SHA-256 摘要和 `used` 标记复用。

离线重试的后端基础是 `clientSubmissionId`：同一员工和同一标识命中已有提交时直接返回原回执；
数据库迁移 V25 为该字段建立部分唯一索引。照片上传也以 `uploadId` 去重，并在提交时
要求未使用且摘要一致。

### 2.5 安全与权限

- 登录使用工号、密码和 BCrypt 校验；登录成功后轮换会话 ID 并保存到
  `HttpSessionSecurityContextRepository`；
- 默认所有请求需要认证，`/api/auth/login`、`/api/auth/csrf`、`/actuator/health` 放行；
- `/api/admin/**` 要求 `ROLE_ADMIN`；
- 账号角色为 `ADMIN`、`EMPLOYEE`、`INSPECTOR`、`TECHNICIAN`，账号操作写入
  `account_audit`，并用 `administrator_guard` 行锁保护管理员变更；
- 密码重置、账号禁用、角色变更和交接均有状态/责任人校验。

### 2.6 调度与运行时

应用启用 `@EnableScheduling`。`ScheduleRunner` 在 `ApplicationReadyEvent` 补生成
错过的日期，并在 Asia/Shanghai 时区每天 `00:05` 生成当天任务；生成失败进入
`schedule_failure`，可通过管理端重试。该调度器随 API 进程运行，没有发现
Quartz、XXL-JOB 或分布式锁调度依赖。

## 3. 工程规范

| 规范项 | 工具 | 配置文件 | 说明 |
| :--- | :--- | :--- | :--- |
| 构建 | Maven | `backend/pom.xml` | 单模块，Spring Boot Maven Plugin 打包 |
| 容器构建 | Docker 多阶段 | `backend/Dockerfile` | Maven 3.9.9 + Temurin 21 构建，Temurin 21 JRE 运行 |
| 本地运行编排 | Docker Compose | `docker-compose.yml` | PostgreSQL、SeaweedFS、API、管理端和小程序构建单元 |
| 数据库迁移 | Flyway | `backend/src/main/resources/db/migration` | V1-V25 增量迁移，应用启动时启用 |
| 数据库校验 | JPA validate | `application.properties` | `spring.jpa.hibernate.ddl-auto=validate` |
| API 健康检查 | Compose healthcheck | `docker-compose.yml` | API 检查 `/api/auth/csrf`；安全规则另放行 `/actuator/health` |
| 测试依赖 | Spring Test / Web MVC Test / Security Test | `backend/pom.xml` | 依赖已声明；测试源码和覆盖率配置不在本次读取范围 |
| CI/CD | 未在本次读取范围 | - | 未读取 `.github`、Jenkins 或 GitLab 配置，不作存在性结论 |
| 代码规范 | 未在本次读取范围 | - | 未读取 Checkstyle、SpotBugs 或前端 lint 配置，不作存在性结论 |

## 4. 端口、环境与部署

| 组件 | 默认端口/地址 | 来源 |
| :--- | :--- | :--- |
| API | 8081 | `SMARTINSPECT_API_PORT` 默认值 |
| PostgreSQL | 宿主 127.0.0.1:55432 -> 容器 5432 | `docker-compose.yml` |
| SeaweedFS S3 | 宿主 127.0.0.1:8333 | `docker-compose.yml` |
| 管理端 | 8080 -> 容器 80 | `docker-compose.yml` |
| 小程序构建 | `VITE_API_BASE_URL` 默认 http://localhost:8081 | `docker-compose.yml` |

关键环境变量包括 `SMARTINSPECT_DB_URL`、`SMARTINSPECT_DB_USERNAME`、
`SMARTINSPECT_DB_PASSWORD`、`SMARTINSPECT_S3_ENDPOINT`、
`SMARTINSPECT_S3_ACCESS_KEY`、`SMARTINSPECT_S3_SECRET_KEY`、
`SMARTINSPECT_S3_BUCKET`、`SMARTINSPECT_BOOTSTRAP_PASSWORD` 和
`SMARTINSPECT_API_PORT`。

## 5. 证据索引（本产物）

以下行号对应本次扫描读取的文件，供后续评审复核：

- `backend/pom.xml:3-6`：Spring Boot 4.2.1、Java 21、AWS SDK BOM 2.61.7；
- `backend/pom.xml:8-20`：Web、Security、JPA、Validation、Flyway、S3、PostgreSQL 和测试依赖；
- `backend/src/main/resources/application.properties:1-14`：数据库、JPA、Flyway、端口和 S3 配置；
- `backend/src/main/java/com/smartinspect/SmartInspectApplication.java:7-12`：应用入口和调度启用；
- `backend/src/main/java/com/smartinspect/SecurityConfiguration.java:18-48`：会话、CSRF、角色授权和 BCrypt；
- `backend/src/main/java/com/smartinspect/auth/AuthController.java:34-85`：登录、改密、会话和 CSRF 接口；
- `backend/src/main/java/com/smartinspect/planning/ScheduleRunner.java:26-60`：启动补跑和每日任务生成；
- `backend/src/main/java/com/smartinspect/planning/PlanningController.java:162-180`：离线预加载接口；
- `backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:36-78`：提交、幂等和异常处置；
- `backend/src/main/java/com/smartinspect/inspections/InspectionSubmissionController.java:81-95`：照片暂存、摘要校验和读取；
- `backend/src/main/java/com/smartinspect/inspections/InspectionSubmission.java:10-25`：提交实体和 `clientSubmissionId`；
- `backend/src/main/java/com/smartinspect/repairs/RepairOrder.java:16-31`：工单状态机和乐观锁版本；
- `backend/src/main/java/com/smartinspect/repairs/RepairDispatchController.java:31-48`：派单、验收、关闭和维修记录；
- `backend/src/main/java/com/smartinspect/repairs/ObjectStorageConfiguration.java:18-22`：S3 客户端配置；
- `backend/src/main/java/com/smartinspect/repairs/PrivateObjectStorage.java:11-13`：对象写入与读取；
- `backend/src/main/resources/db/migration/V25__inspection_idempotency_photos.sql:1-13`：提交幂等和照片唯一约束；
- `backend/src/main/resources/db/migration/V21__account_audit.sql:1-8`：账号审计表；
- `backend/Dockerfile:1-11`：多阶段 Maven/JRE 镜像和 8081 端口；
- `docker-compose.yml:1-72`：PostgreSQL、SeaweedFS、API、管理端和小程序构建编排；
- `admin-web/package.json:6-22`：管理端脚本和 Vue/Element Plus/Vite 版本；
- `mini-program/package.json:6-26`：uni-app、Vue、Vite、Vitest 版本和构建脚本。