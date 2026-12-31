# 无 Docker 本地启动

1. 启动 PostgreSQL 17，创建 `smartinspect_dev`、`smartinspect_test` 和运行账号。
2. 启动兼容 S3 的对象存储，设置 `SMARTINSPECT_S3_ENDPOINT`。
3. 设置数据库环境变量后运行：

```powershell
$env:SMARTINSPECT_DB_URL = 'jdbc:postgresql://127.0.0.1:55432/smartinspect_dev'
$env:SMARTINSPECT_DB_USERNAME = 'smartinspect_app'
mvn -f backend/pom.xml spring-boot:run
```

4. 管理端另开终端：

```powershell
npm --prefix admin-web install
npm --prefix admin-web run dev
```

开发、测试和演示数据使用独立数据库。首次登录必须修改管理员密码；测试命令和构建命令见 `docs/development.md`。

## 可选 V2 服务配置

- `SMARTINSPECT_REGISTRATION_VERIFICATION_CODE` 配置平台分发的试用注册码。未设置时，自助试用入口返回“暂未开放”。该码是平台注册门槛，不验证填写邮箱的所有权。
- `SMARTINSPECT_PLATFORM_USERNAME` 和 `SMARTINSPECT_PLATFORM_PASSWORD` 配置平台管理员账号。
- `SMARTINSPECT_AI_ENDPOINT`、`SMARTINSPECT_AI_API_KEY` 和 `SMARTINSPECT_AI_MODEL` 配置 OpenAI 兼容的 Chat Completions 服务。三项需同时设置；未配置时不会伪造诊断，知识库检索和出处仍可使用。另设 `SMARTINSPECT_AI_VISION_MODEL` 才会启用图像识别。
- `SMARTINSPECT_WECHAT_APP_ID`、`SMARTINSPECT_WECHAT_APP_SECRET` 用于登录后绑定小程序 openid；四个 `SMARTINSPECT_WECHAT_TEMPLATE_REPAIR_*` 变量配置对应事件模板 ID。模板字段需包含 `thing1`（工单号）和 `thing2`（通知内容）。用户在小程序中逐类授权后，后台最多每 30 秒检查一次待发送通知；成功发送后消费该类单次授权，失败按退避重试最多 5 次。未配置服务端凭据或模板时保留站内通知；真实微信投递仍需在已登记的小程序与真实授权账号中验收。
- 配置企业回调前设置至少 32 字符的随机 `SMARTINSPECT_WEBHOOK_ENCRYPTION_KEY`。回调签名密钥以 AES-GCM 加密存储；管理端支持通用 HMAC、企业微信机器人和钉钉机器人格式，失败自动重试并保留投递状态。实际平台接收仍需企业自己的 HTTPS 测试群机器人和凭据。
- 企业管理员可在“企业开放接口凭据”创建带范围的 bearer 密钥；明文只返回一次。开放接口 v1 为 `/api/open/v1/equipment`、`/inspections`、`/repairs` 和 `/reports/stats`，范围依次为 `EQUIPMENT_READ`、`INSPECTION_READ`、`REPAIR_READ`、`REPORT_READ`。
- 试用配额为 14 天、25 台设备、10 个账号、每月 100 次 AI 请求。套餐账单目前是模拟账单，套餐价格为零元占位，不代表商业价格或实际扣费。
