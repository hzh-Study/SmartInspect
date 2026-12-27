# 容器交付与持久化

## 构建启动

```bash
cp .env.example .env
docker compose --profile demo up -d --build
```

服务包括 PostgreSQL、SeaweedFS、API 和管理端。SeaweedFS 固定为 `chrislusf/seaweedfs:3.60`，镜像摘要为 `sha256:66aabe1124712792fd26e1976de3fd56dcf50b8d88f86f299a6a8d8d574e24ea`。数据库卷为 `smartinspect-pgdata`，照片卷为 `smartinspect-storage`。重复启动不会清空卷。

## 重建与恢复

```bash
docker compose up -d --build api admin
docker compose down
docker compose up -d
```

业务数据和照片保存在命名卷中。备份与恢复示例：

```bash
docker compose exec db pg_dump -U smartinspect_app smartinspect > backup.sql
docker compose down
docker compose up -d db
docker compose exec -T db psql -U smartinspect_app smartinspect < backup.sql
```

对象存储卷可直接归档：

```bash
docker run --rm -v smartinspect_smartinspect-storage:/data -v "$PWD":/backup alpine tar czf /backup/seaweedfs.tar.gz -C /data .
```

## 小程序镜像

```bash
docker compose run --rm mp-build
```

产物位于容器 `/out`，导出后导入微信开发者工具。真机 API 地址必须使用手机可达域名，不能使用 Compose 服务名。
