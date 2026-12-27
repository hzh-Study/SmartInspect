# 项目上下文

- project-mode: greenfield
- **项目目标**　智巡云 SmartInspect 是个人简历作品。以星辰科技产业园为模拟企业，演示从设备巡检到报修、派单、维修和验收的全过程。
- **业务域**　单企业园区设备巡检与维修。
- **判定依据**　当前仓库尚无稳定业务代码，按首版基线设计评审。评审以基线架构合理性、可扩展性、运维可行性为主，不以历史兼容性为主。

## 已确认需求

巡检员可以预加载任务，在断网期间继续巡检。发现异常后，由巡检员决定是否报修。恢复网络后允许重试，同一次提交应去重。后端使用 Java，移动端优先采用 uni-app。本地开发和测试无需 Docker，部署保留镜像方式。

## 首版设计

以下为 [SmartInspect PRD 1.1](../../SmartInspect-PRD.md) 的拟定方案，尚未实现。

- **架构风格**　Java 模块化单体，为微信小程序和 Web 管理端提供后端服务。
- **技术栈**　后端拟采用 Java 21、Spring Boot 4、Maven、Spring Security 和 Spring Data JPA。数据层拟采用 PostgreSQL 和 Flyway，文件存储拟使用 SeaweedFS 的 S3 接口。
- **客户端**　微信小程序拟采用 uni-app、Vue 3、TypeScript 和 Pinia。Web 管理端拟采用 Vue 3、Vite、TypeScript 和 Element Plus。
- **环境**　计划支持本地直接运行应用及依赖，部署和容器验收保留 Docker Compose，使用 Nginx 作为部署入口。

## 运行方式

以下命令是计划中的入口，需等 Compose 配置落地后验证。

| 目标 | 计划命令 |
| --- | --- |
| 构建并启动演示环境 | `docker compose --profile demo up -d --build` |
| 构建微信小程序 | `docker compose run --rm mp-build` |

## 测试入口

后端计划使用 JUnit、Spring Boot Test 和独立 PostgreSQL 测试数据库，本地运行不依赖测试容器，容器环境可另行验证。微信小程序计划在真机上预加载巡检任务，断网记录异常，分别选择报修和不报修，再联网重试，核对报修选择和记录数量。

## 待确认项

- 开发、测试与部署环境的实际启动命令，以及演示和小程序构建命令的验证结果。<!-- TODO: 待确认 -->
- 后端与前端的具体测试命令、小程序真机测试步骤及测试数据。<!-- TODO: 待确认 -->
