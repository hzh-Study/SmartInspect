# 智巡云知识库

| 文件/目录 | 定位 | 加载时机 |
| --- | --- | --- |
| [project-context.md](project-context.md) | 已确认目标、业务约束、扫描基线、运行与测试计划 | propose/apply 必读；涉及项目方向或验证时 |
| [architecture.md](architecture.md) | Java/Spring 技术栈、模块化单体、运行与部署扫描证据 | 涉及技术栈、模块、部署或运行配置时 |
| [domain-model.md](domain-model.md) | 领域能力、状态和数据读写模型 | 涉及业务流程、领域对象或数据归属时 |
| [domain-mapping.md](domain-mapping.md) | 产品别名到业务域的人工映射表 | 解析产品用语或业务域时 |
| [service-boundary.md](service-boundary.md) | 后端负责与不负责的范围 | 涉及集成、服务职责或数据边界时 |
| [service-meta.yaml](service-meta.yaml) | 服务名、角色、上下游、数据与能力元数据 | 涉及服务目录、依赖或能力清单时 |
| [database/index.md](database/index.md) | PostgreSQL schema 与 47 张表的清单入口 | 涉及持久化、迁移、查询或数据关系时 |
| [database/er.md](database/er.md) | 数据表关系图 | 涉及实体关系或迁移影响时 |
| [api/index.md](api/index.md) | HTTP REST 接口总览（148 个接口） | 涉及 API 或客户端兼容时 |
| [api/ai-api.md](api/ai-api.md) | AI 辅助与识别接口 | 涉及 AI 接口时 |
| [api/auth-api.md](api/auth-api.md) | 认证、组织与平台管理接口 | 涉及登录、权限或组织管理时 |
| [api/catalog-api.md](api/catalog-api.md) | 设备目录与知识库接口 | 涉及设备台账或知识文章时 |
| [api/demo-api.md](api/demo-api.md) | 演示数据接口 | 涉及演示数据时 |
| [api/inspections-api.md](api/inspections-api.md) | 巡检提交接口 | 涉及任务执行、离线提交或去重时 |
| [api/integrations-api.md](api/integrations-api.md) | Webhook 集成接口 | 涉及开放集成或 webhook 时 |
| [api/planning-api.md](api/planning-api.md) | 计划与任务接口 | 涉及排程、派发或任务转派时 |
| [api/repairs-api.md](api/repairs-api.md) | 维修、通知与统计接口 | 涉及报修、维修或通知时 |
| [local-startup.md](local-startup.md) | 本地开发启动说明 | 搭建环境或运行服务时 |
| [prd/index.md](prd/index.md) | 产品需求知识入口及原始 PRD 来源 | 涉及目标范围或产品需求时 |
| [exp/index.md](exp/index.md) | 体验验收记录入口与未完成验证事项 | 涉及真机、部署或演示验收时 |

扫描清单是当前实现证据；已确认的长期约束以 [项目约束](../harness/index.md) 为准。
