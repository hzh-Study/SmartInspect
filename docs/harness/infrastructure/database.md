# 数据库规范

## 当前基线

单 PostgreSQL 数据源；Flyway SQL 迁移 V1–V79 是 schema 变化依据，Hibernate 启动时校验 schema。扫描清单合并后有 47 张表。Spring Data JPA / Hibernate 与 JdbcTemplate 均在持久化路径中出现。详见 [数据库知识索引](../../knowledge/database/index.md) 和 ER 文档。

## 变更要求

- 数据模型变更需同步 Flyway 迁移、实体/Repository（适用时）及数据库知识；迁移和 schema 校验结果应有实际证据。
- 保持企业隔离语义，涉及租户数据时核对企业字段及 PostgreSQL RLS 策略。
- 关键并发写入、重复提交和唯一性由数据层约束时，测试实际冲突与重试结果。
- 不假定 MySQL 字段类型、分页插件、软删除列、连接池参数或禁止外键等模板示例属于本项目规范。具体查询计划、在线 DDL 与备份恢复规则：`<!-- TODO: 待确认 -->`。

字段和约束以迁移最终状态为准，当前表清单是知识记录，不单独产生新的硬规则。
