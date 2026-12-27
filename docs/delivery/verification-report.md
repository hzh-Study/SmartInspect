# 交付实测记录

## 已执行

- 后端 Maven 测试：`mvn test`（组合测试与全量测试见最终 Apply 证据）。
- 管理端：`npm run build`。
- 小程序：`npm test`、`npm run build:mp-weixin`。
- PostgreSQL 17 测试库 Flyway 迁移至 V25。
- 演示样例幂等 seed 与确认式 reset 测试通过。
- 离线队列账号隔离、待同步去重和网络错误识别 Vitest 通过。

## 需要环境才能完成

- Docker Compose 构建、容器重建、命名卷备份恢复。
- k6 规模与并发性能采样。
- 微信 iOS/Android 真机离线、补传、冲突和照片验收。
- 五分钟演示录屏与两次计时记录。

上述项目在当前交付机缺少 Docker、k6 和真机时保持 MANUAL/待验证，不能用模拟结果替代。


## 状态说明

T-20 至 T-23 的 `completed` 表示容器、构建、性能、演示和交付材料的实现与脚本已落库；其中需要外部 Docker、k6、微信真机和录屏的验收项仍按上表标记为 MANUAL/待验证，不把未执行的环境验收写成实测通过。Apply 的 `verify-report.md` 会按 AC 逐项引用真实命令或 MANUAL 证据。
