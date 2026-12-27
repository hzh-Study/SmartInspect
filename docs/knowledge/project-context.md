# 项目上下文

- project-mode: greenfield
- **项目目标**　智巡云 SmartInspect 是个人简历作品。以星辰科技产业园为模拟企业，演示从设备巡检到报修、派单、维修和验收的全过程。
- **业务域**　单企业园区设备巡检与维修。
- **当前状态**　首版业务功能已实现并通过自动化构建和测试；容器、性能和真机验收仍待验证。

## 已确认需求

巡检员可以预加载任务，在断网期间继续巡检。发现异常后，由巡检员决定是否报修。恢复网络后允许重试，同一次提交应去重。后端使用 Java，移动端优先采用 uni-app。本地开发和测试无需 Docker，部署保留镜像方式。

## 首版设计

首版依据 [SmartInspect PRD 1.1](../../SmartInspect-PRD.md) 实现。

- **架构风格**　Spring Boot 模块化单体，为微信小程序和 Web 管理端提供服务；模块覆盖账号、设备台账、巡检计划、巡检提交和维修流程。
- **数据与文件**　使用 PostgreSQL、Flyway 迁移和 SeaweedFS S3 接口存储照片。
- **客户端**　微信小程序使用 uni-app；Web 管理端使用 Vue 3、Vite 和 TypeScript。客户端保存离线草稿和待同步队列，服务端按提交标识去重。
- **环境**　支持本地开发；部署配置使用 Docker Compose 和 Nginx，容器验收仍待执行。

## 运行方式

本地运行步骤见 [本地启动说明](../local-startup.md)。以下容器命令已提供配置，仍需在 Docker 环境中验证。

| 目标 | 命令 |
| --- | --- |
| 构建并启动演示环境 | `docker compose --profile demo up -d --build` |
| 构建微信小程序 | `docker compose run --rm mp-build` |

## 测试入口

后端在 `backend` 目录执行 `mvn -q clean test`；管理端在 `admin-web` 执行 `npm run build` 和 `npx playwright test`；小程序在 `mini-program` 执行 `npm test` 和 `npm run build:mp-weixin`。上述自动化命令已通过。真机仍需验证预加载、断网记录、报修选择和联网重试。

## 待确认项

- Docker Compose 构建、容器重建及卷备份恢复。
- k6 实际性能采样、iOS/Android 真机验收及两次五分钟演示录屏。
