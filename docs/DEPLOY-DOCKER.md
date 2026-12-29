# ResBox 后端容器化与 CI/CD 说明（纯环境变量版）

`Dockerfile` 只做“运行镜像”（Jar 里已有全部依赖），`docker-compose.yml` 管服务器上的服务编排，`.github/workflows/backend-cicd.yml` 管“编译 → 打镜像 → 推阿里云 ACR → 部署”。**所有配置只来自 `.env`，不挂载任何配置文件；镜像统一走阿里云容器镜像服务 ACR。**

## 一、配置来源

| 文件 | 作用 | 是否进 Git |
|---|---|---|
| `.env.example` | 全部变量的模板（占位值） | 是 |
| `.env` | 服务器 / 本机的真实值 | 否 |
| `application.yml` | 只留占位符 `${...}` 和本地默认值 | 是 |

`application.yml` 必须使用纯 env 版（`spring.config.import` 已注释掉，`aliyun.oss.*` / `chat-model.api-key` / `mail.*` 全部指向环境变量名），否则改了 `.env` 也不会生效。

`JWT_SECRET` 那一行确认是 `${JWT_SECRET:...}` 形式——原仓库是 `JWT_SECRET:resbox-...`，形不成占位符，环境变量永远读不到。

## 二、变量清单

| 分组 | 变量 | 必填 |
|---|---|---|
| 镜像仓库（ACR） | `ACR_REGISTRY`、`ACR_NAMESPACE`、`IMAGE_TAG` | 是 / 是 / 可默认 latest |
| 应用 | `APP_PORT`、`JWT_SECRET`、`JWT_ACCESS_EXP_SECONDS`、`JAVA_OPTS` | `JWT_SECRET` 必填 |
| OSS | `ALIYUN_OSS_ENDPOINT`、`ALIYUN_OSS_REGION`、`ALIYUN_OSS_BUCKETNAME`、`ALIYUN_OSS_ACCESSKEYID`、`ALIYUN_OSS_ACCESSKEYSECRET`、`ALIYUN_OSS_EXPIRATION` | 前五个必填 |
| 大模型 | `CHAT_MODEL_API_KEY` | 是 |
| 邮件 | `MAIL_USERNAME`、`MAIL_PASSWORD`、`MAIL_FROM`、`MAIL_TO` | 全部必填 |
| MySQL | `MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DATABASE`、`MYSQL_USER`、`MYSQL_PASSWORD` | `MYSQL_PASSWORD` 必填 |
| Redis | `REDIS_HOST`、`REDIS_PORT`、`REDIS_DATABASE`、`REDIS_PASSWORD` | 否 |
| RabbitMQ | `RABBITMQ_HOST`、`RABBITMQ_PORT`、`RABBITMQ_MGMT_PORT`、`RABBITMQ_USER`、`RABBITMQ_PASSWORD`、`RABBITMQ_VHOST` | `RABBITMQ_PASSWORD` 必填 |

`docker-compose.yml` 里对必填项用了 `${VAR:?提示}`，缺一个就会在 `docker compose up` 阶段直接报“缺少 XXX”，不用等 Java 起不来再看堆栈。

## 三、GitHub Secrets

| Secret | 用途 |
|---|---|
| `ACR_USERNAME` | 阿里云账号全名（控制台 → 右上角头像可见） |
| `ACR_PASSWORD` | ACR 控制台“访问凭证”里设置的**固定密码** |
| `ACR_NAMESPACE` | ACR 中创建的命名空间名称 |
| `SSH_HOST` / `SSH_USER` / `SSH_PRIVATE_KEY` | 部署服务器与私钥全文，公钥加入服务器 `~/.ssh/authorized_keys` |
| `SSH_PORT` | 可选，默认 22 |

`.env` 内容不建议塞进 GitHub Secrets——它包含 OSS 密钥等长期凭据，放服务器本地 600 权限文件更收敛。

## 三之补充、ACR 侧一次性操作

1. ACR 控制台创建命名空间，并在其中创建镜像仓库 `resbox-backend`（类型选**本地仓库**，不要勾选“代码变更自动构建”）。
2. “访问凭证”里设置固定密码（已用于本地 `docker login`，同一套填进 Secrets 即可）。
3. 首次部署若用 `--profile full` 起中间件，需在 ACR 里再建 `mysql`、`redis`、`rabbitmq` 三个仓库，然后在 Actions 页面手动触发 workflow，勾选 `mirror_base`，把 `mysql:8.0.45`、`redis:8.4`、`rabbitmq:4.3-management` 转推到 ACR（只需一次）。
4. `Dockerfile` 的基础镜像 `eclipse-temurin:25-jre-noble` 由 GitHub Actions（境外 runner）在构建时从 Docker Hub 拉取，不经服务器；若 runner 也拉不动，需另行把该基础镜像转推到 ACR 并改 `FROM` 为 ACR 地址。

## 四、服务器一次性准备

```bash
sudo mkdir -p /opt/resbox && cd /opt/resbox
# docker-compose.yml 首次手动拷一份（之后 CI 每次覆盖）
scp docker-compose.yml root@<server>:/opt/resbox/

cp .env.example .env        # 没有 .env.example 就手写，按第二节清单
chmod 600 .env && vi .env

docker compose config       # 提前校验变量与语法，缺变量这里就会报
```

`SSH_USER` 需在 `docker` 组内。

## 五、两种启动方式

```bash
# A. 服务器已有 MySQL/Redis/RabbitMQ：只起后端
docker compose up -d

# B. 干净服务器，中间件一起起（首次会执行 docs/mysql-schema.sql 建库建表）
docker compose --profile full up -d mysql redis rabbitmq
docker compose up -d resbox-backend

# 中间件用宿主机实例时，把 .env 里 MYSQL_HOST/REDIS_HOST/RABBITMQ_HOST 改成 host.docker.internal
```

`restart: unless-stopped` 兜住“中间件还没 ready 就启动”的时序问题，失败会自动重试，不需要 `depends_on`。

## 六、本地（Windows）验证

```powershell
mvn -B -DskipTests package           # 先编译
docker build -t resbox-backend:local .

# 用 .env 起容器：Compose 会自动读当前目录的 .env（ACR_REGISTRY / ACR_NAMESPACE 先填好）
docker compose up -d resbox-backend
docker compose logs -f resbox-backend
```

直接 `java -jar` 跑（不经 Docker）时 Spring 不认 `.env`，要么在 IDEA 的 Run Configuration 里填 `KEY=VALUE`，要么临时 `$env:MAIL_USERNAME="..."`。

## 七、流水线行为

1. `compile`：JDK 25 + `mvn -B -DskipTests package`，产物 `res-box-starter/target/res-box-starter-0.0.1-SNAPSHOT.jar`，作为 artifact 传到下一 job。
2. `docker`：取回 Jar → `docker build` → 推 ACR 的 `latest` 和 `sha-<7位>` 两个 tag，用 GHA 缓存加速。
3. `deploy`：scp `docker-compose.yml` 到 `/opt/resbox`（已存在则覆盖）→ SSH 校验 `.env` 存在 → 用 Secrets 里的 ACR 账号密码 `docker login` → `docker compose pull` + `up -d --no-deps --force-recreate resbox-backend` → 最多等 90 秒访问 `/api/resource/category/list`，失败打印最近 200 行日志并让流水线红掉。

## 八、常见失败

| 现象 | 原因 / 处理 |
|---|---|
| `缺少 ALIYUN_OSS_BUCKETNAME`（compose 阶段） | `.env` 变量名拼错或没填，按第二节清单核对 |
| 启动报 `Could not resolve placeholder 'MAIL_FROM'` | 容器里没拿到该变量：`docker exec resbox-backend env \| grep MAIL` 确认 |
| `JWT_SECRET 未设置` | `.env` 缺 `JWT_SECRET`，compose 变量校验直接拒绝启动 |
| 启动报 `Access denied` / `Unknown database` | `MYSQL_*` 与实际库不一致；`docs/mysql-schema.sql` 未导入 |
| `image ... not found` | ACR 上还没有该 tag，先让 `compile`/`docker` 两个 job 跑通 |
| `unauthorized` / `denied` 拉取镜像 | ACR 登录失败：确认 `ACR_USERNAME` 是账号全名、`ACR_PASSWORD` 是固定密码、`ACR_NAMESPACE` 已创建 |
| `--profile full` 报 `pull access denied` | ACR 里还没建 `mysql`/`redis`/`rabbitmq` 仓库，或没勾选 `mirror_base` 转推 |
| 密钥明明填了却不认 | `.env` 是 CRLF 换行，值尾部混入 `\r`；或用 `$` 未转义成 `$$` |
| 健康检查一直失败但容器在跑 | 后端连不上 MySQL/Redis/RabbitMQ，`docker logs resbox-backend` 看具体报错 |
| 端口占用 | `.env` 改 `APP_PORT`，同步调整 Nginx 反代 |

## 九、回滚

不需要重新构建，指定上一个 tag 重建即可：

```bash
cd /opt/resbox
IMAGE_TAG=sha-<上一个提交前7位> docker compose up -d --no-deps --force-recreate resbox-backend
```

> （注：部分内容由豆包 AI 生成）