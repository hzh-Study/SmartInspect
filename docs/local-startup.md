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
