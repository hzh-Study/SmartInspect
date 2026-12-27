# 本地开发（无需 Docker）

## 环境

- JDK 21
- Maven 3.9+
- Node.js 22 LTS 与 npm
- PostgreSQL 17，开发库 `smartinspect_dev`、测试库 `smartinspect_test`，运行账号 `smartinspect_app`
- S3 兼容对象存储（本机使用 SeaweedFS；故障报修照片会保存到私有桶）

数据库与对象存储地址通过环境变量提供。默认 PostgreSQL 地址是 `127.0.0.1:55432`，账号 `smartinspect_app`。密码可通过 `SMARTINSPECT_DB_PASSWORD` 设置。测试只连 `smartinspect_test`，业务表夹具仅清理该库中的测试记录，并模拟 S3 上传。

## 启动 API 与管理端

先启动 PostgreSQL 和本地对象存储。然后分别开两个终端：

```powershell
$env:SMARTINSPECT_DB_URL = 'jdbc:postgresql://127.0.0.1:55432/smartinspect_dev'
$env:SMARTINSPECT_DB_USERNAME = 'smartinspect_app'
# 如设置了数据库密码，再设置 SMARTINSPECT_DB_PASSWORD
# SeaweedFS 默认地址为 http://127.0.0.1:8333；设置 SMARTINSPECT_S3_ACCESS_KEY、SMARTINSPECT_S3_SECRET_KEY 与 SMARTINSPECT_S3_BUCKET
mvn -f backend/pom.xml spring-boot:run
```

首次启动会由 Flyway 建立表，并在 API 启动日志中输出一次性随机管理员密码；工号默认为 `admin`。设置 `SMARTINSPECT_BOOTSTRAP_EMPLOYEE_NO`、`SMARTINSPECT_BOOTSTRAP_NAME`、`SMARTINSPECT_BOOTSTRAP_PASSWORD` 可覆盖初始值。管理员登录后必须修改密码。登录状态保存在 HTTP-only 服务端会话中，写操作使用 CSRF 防护。

```powershell
npm --prefix admin-web install
npm --prefix admin-web run dev
```

打开 Vite 输出的本机地址（默认 `http://localhost:5173`）。Vite 将 `/api` 转发至本机 API（默认 `127.0.0.1:8081`，可用 `SMARTINSPECT_API_PORT` 修改）。登录页支持首次改密、员工账号/角色维护和设备档案/检查标准管理；计划可预览并发布，API 会将检查标准复制到当日任务快照。员工在小程序设备查询后可手动提交故障报修并跟踪本人单号；照片限制为 JPEG/PNG、1 MB。

## 微信小程序

见 [mini-program/README.md](../mini-program/README.md)。模拟器导入目录为 `mini-program/dist/build/mp-weixin`。手机联调需提供手机可达的 API 域名并配置微信合法域名。

## 测试

```powershell
$env:SMARTINSPECT_TEST_DB_URL = 'jdbc:postgresql://127.0.0.1:55432/smartinspect_test'
$env:SMARTINSPECT_DB_USERNAME = 'smartinspect_app'
mvn -f backend/pom.xml test
npm --prefix admin-web run build
npm --prefix mini-program run build:mp-weixin
```

不要将测试 URL 指向 `smartinspect_dev`。`.env` 与凭据不应提交。Docker Compose 镜像部署在后续交付任务中实现。


