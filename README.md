# ResBox 后端（Resource Box Backend）

ResBox 是一个开源资源分享站。后端基于 Spring Boot 4 + JDK 25 构建，当前为 **Maven 多模块单体**（`res-box-starter` 单进程启动，默认端口 `8080`），向用户端（`5174`）与管理端（`5173`）提供 `/api/**` 接口。

本文以**部署教程**为主，项目介绍与技术栈为辅。按第四章从上到下执行即可完成本地/服务器部署。

---

## 一、项目简介

| 能力 | 说明 |
|---|---|
| 用户与鉴权 | 注册/登录、管理员登录、双 token（短 JWT 30 分钟 + Redis 长 token 7 天且每次刷新轮换）、角色版本即时失效、IP/用户滑动窗口限流（429） |
| 资源管理 | 资源增删改查、分类管理、正文内容块（文字/图片/链接）、`title` 全文检索（MySQL ngram）、封面与图片走阿里云 OSS 预签名 |
| 用户互动 | 浏览历史、收藏、评论（楼中楼/置顶/点赞）、投诉举报、站内消息 |
| 内容安全 | AC 自动机敏感词过滤 + 大模型 AI 审核 + 人工投诉处置，异步结果经 MQ 回写；接口耗时告警与邮件通知 |
| 基础设施 | Redis 缓存与限流、RabbitMQ 异步与死信队列、定时任务（敏感词同步/统计/告警邮件） |

接口前缀：`/api/user`、`/api/resource`、`/api/interaction`、`/api/audit`、`/api/statistic`。
除标注 `@NeedUser` / `@NeedAdmin` 的接口外，其余接口可匿名访问。

---

## 二、技术栈

| 类别 | 选型（以 `pom.xml` 为准） |
|---|---|
| 语言 / JDK | Java 25（开启虚拟线程） |
| 框架 | Spring Boot 4.1.1（Spring MVC，单体） |
| 持久层 | MyBatis-Plus 3.5.17（`mybatis-plus-spring-boot4-starter` + `jsqlparser`，分页方言 MySQL） |
| 数据库 | MySQL 8.0，字符集 `utf8mb4` / `utf8mb4_unicode_ci` |
| 缓存 / 限流 | Redis（`StringRedisTemplate` + Lua 滑动窗口） |
| 消息队列 | RabbitMQ（手动 ACK、prefetch 10、死信队列、publisher confirm） |
| 大模型审核 | LangChain4j 1.20.0-beta30（OpenAI 兼容接口，如通义千问） |
| 敏感词 | Aho-Corasick（`ahocorasick` 0.6.3） |
| 对象存储 | 阿里云 OSS SDK v2（`alibabacloud-oss-v2` 0.6.0，私有读 + 60 秒预签名） |
| 鉴权 / 加密 | 自实现 HS256 JWT + Redis UUID 长 token；bcrypt 密码哈希 |
| 邮件 | Spring Mail（SMTP over SSL，用于告警） |
| 构建 | Maven，Lombok |

---

## 三、模块结构

```
res-box后端/
├── pom.xml                  # 父工程（聚合 + 依赖版本管理）
├── res-box-starter/         # 唯一启动入口：启动类、5 个 Controller、拦截器、统计任务、application.yml
├── res-box-api/             # 契约层：Service 接口、DTO/VO、Result/PageResult
├── res-box-common/          # 公共组件：配置、工具、异常、告警、鉴权 token、AOP
├── res-box-user/            # 用户 / 角色
├── res-box-resource/        # 资源 / 分类 / 资源正文（OSS）
├── res-box-interaction/     # 历史 / 收藏 / 评论 / 点赞 / 投诉 / 消息
└── res-box-audit/           # 敏感词、AI 审核、投诉与审核消费、告警
```

> 说明：当前仓库实际形态为「单体多模块」，启动类为 `com.resbox.starter.ResBoxStarterApplication`，不依赖 Nacos / 网关。仓库内其他文档中描述的微服务拆分（5 服务 + Gateway）属于后续规划，尚未落地。

---

## 四、部署教程

### 4.1 环境要求

| 软件 | 版本 / 要求 |
|---|---|
| JDK | **25**（必须，`pom.xml` 中 `java.version=25`） |
| Maven | 3.9+（或直接用 IntelliJ IDEA 内置 Maven） |
| Docker | Docker Desktop / Docker Engine + Compose 插件（用于一键启动中间件；也可自备 MySQL/Redis/RabbitMQ） |
| 操作系统 | Windows / Linux / macOS 均可 |
| 网络 | 可访问 Maven 仓库；如启用对应功能还需能访问阿里云 OSS、大模型 API、SMTP 邮箱服务 |

部署涉及端口（确保未被占用）：

| 端口 | 用途 |
|---|---|
| `8080` | 后端 HTTP 服务（前端 `/api` 代理目标） |
| `3306` | MySQL |
| `6379` | Redis |
| `5672` / `15672` | RabbitMQ AMQP / 管理台 |
| `8848` / `9848` / `8088` | Nacos（当前单体**不使用**，compose 中仅为后续微服务预留，可不启动） |
| `5173` / `5174` | 管理端 / 用户端前端开发端口（仅前端联调时需要） |

### 4.2 部署流程总览

1. 启动中间件（MySQL / Redis / RabbitMQ）→ 2. 导入建库建表脚本 → 3. 填写 `application-config.yml` → 4. Maven 打包 → 5. 启动 Jar → 6. 验证接口。

以下命令默认在**项目根目录**（即 `res-box后端` 的上一级目录，包含 `deploy/`、`docs/`）下执行。

---

### 4.3 第一步：启动中间件

项目在 `deploy/docker-compose.yml` 中提供了中间件编排（MySQL 8.0.45 / Redis 8.4 / RabbitMQ 4.3 / Nacos 3.2.4）。

```powershell
# 只启动当前单体必需的三个中间件
docker compose -f deploy/docker-compose.yml up -d mysql redis rabbitmq

# 查看状态（等待 healthy）
docker compose -f deploy/docker-compose.yml ps
```

启动后的连接信息（与默认配置文件一致）：

| 中间件 | 地址 | 账号 / 密码 | 备注 |
|---|---|---|---|
| MySQL | `localhost:3306`，库 `res_box` | `root` / `123456` | 已配置 `utf8mb4`、`+08:00` 时区 |
| Redis | `localhost:6379`，db `0` | 无密码 | AOF 持久化 |
| RabbitMQ | `localhost:5672`，管理台 `http://localhost:15672` | `admin` / `123456` | 已创建虚拟主机 `/vhost-res-box` |
| Nacos（可选） | `localhost:8848`，控制台 `http://localhost:8088` | 鉴权关闭 | 单体不使用；需要时再 `docker compose ... up -d nacos` |

> 数据落在 compose 具名卷（`mysql-data`、`redis-data`、`rabbitmq-data`）中；执行 `down` 不会丢数据，`down -v` 才会清空。

---

### 4.4 第二步：初始化数据库

建库建表脚本位于后端仓库 `docs/mysql-schema.sql`（项目根目录下即 `res-box后端/docs/mysql-schema.sql`），已包含 `CREATE DATABASE res_box` + 15 张表 + `resource.title` 的 ngram 全文索引，可重复执行。

**方式 A：首次启动时自动导入（推荐全新环境）**

在第一次 `docker compose up` 之前，把脚本放进 MySQL 初始化目录，容器首次创建空数据卷时会自动执行该目录下的 `*.sql`：

```powershell
Copy-Item res-box后端/docs/mysql-schema.sql deploy/init/mysql/02-schema.sql
docker compose -f deploy/docker-compose.yml up -d mysql redis rabbitmq
```

**方式 B：手动导入（已有数据卷 / 中间件不在容器里）**

```powershell
# PowerShell：先拷贝进容器再执行，避免管道编码问题
docker cp res-box后端/docs/mysql-schema.sql resbox-mysql:/tmp/mysql-schema.sql
docker exec resbox-mysql sh -c "mysql -uroot -p123456 --default-character-set=utf8mb4 < /tmp/mysql-schema.sql"
```

```bash
# Linux / macOS (bash)
docker exec -i resbox-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 < res-box后端/docs/mysql-schema.sql
```

**验证建表结果**（应返回 `15`）：

```powershell
docker exec resbox-mysql mysql -uroot -p123456 -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='res_box';"
```

> 说明：
> - 脚本只包含表结构，不含初始数据。
> - 普通用户通过注册接口创建（`role_id` 默认 `2`）；需要管理员账号时，先注册再提升角色：
>   `UPDATE user SET role_id='1' WHERE username='你的账号';`
> - 若使用自建 MySQL，需保证版本为 8.0、字符集 `utf8mb4`，并按需自行创建 RabbitMQ 虚拟主机 `/vhost-res-box` 与账号 `admin/123456`。

---

### 4.5 第三步：配置 `application-config.yml`

`application.yml` 只保留公共默认值，数据源、Redis、OSS、大模型、邮件等**环境相关配置全部从 `res-box-starter/src/main/resources/application-config.yml` 读取**（`spring.config.import: optional:application-config.yml`）。

该文件已被 `.gitignore` 忽略，克隆后需**自行创建**，完整模板如下（所有键都必须存在，否则启动时报占位符无法解析）：

```yaml
# res-box-starter/src/main/resources/application-config.yml

# 阿里云 OSS：资源封面/图片上传与预签名
aliyun:
  oss:
    endpoint: <oss-endpoint>                # 形如 oss-cn-<region>.aliyuncs.com，按 Bucket 所在地域填写
    region: <oss-region>                    # 形如 cn-<region>
    bucketName: <bucket-name>
    accessKeyId: <access-key-id>
    accessKeySecret: <access-key-secret>
    expiration: 60                          # 预签名有效期（秒）

# 大模型审核（OpenAI 兼容接口，任意兼容服务均可）
chat-model:
  api-key: <llm-api-key>

# 告警邮件（SMTP，以邮箱服务商文档为准）
mail:
  username: <smtp-username>
  password: <smtp-auth-code>                # 邮箱授权码，不是登录密码
  from: <sender-address>
  to: <alert-receiver-address>              # 告警收件人
```

> 上述均为占位符，实际值按你使用的数据库、Redis、OSS、大模型与邮箱服务填写；若使用 4.3 中 `deploy/docker-compose.yml` 启动的本地中间件，对应连接信息见 4.3 的表格。

各配置块的作用与是否必需：

| 配置块 | 作用 | 缺失后果 |
|---|---|---|
| `mysql` / `redis` | 业务数据源与缓存、限流、token 存储 | 启动失败 |
| `aliyun.oss` | 图片上传、列表/详情预签名 URL | 启动失败或图片功能不可用 |
| `chat-model` | AI 内容审核（LangChain4j 启动即装配） | 启动失败或审核走异常兜底 |
| `mail` | 告警邮件发送（`AlarmTask` 每 5 分钟扫描） | 启动失败或告警邮件发不出 |

其他环境相关配置在 `res-box-starter/src/main/resources/application.yml` 中：

| 配置项 | 默认值 | 说明 |
|---|---|---|
| `server.port` | `8080`（未显式配置，Spring Boot 默认值） | 启动时可用 `--server.port=9090` 覆盖 |
| `spring.rabbitmq.host/port/username/password/virtual-host` | `127.0.0.1` / `5672` / `admin` / `123456` / `/vhost-res-box` | 与 `deploy/docker-compose.yml` 一致；使用自建 MQ 时改这里，或启动时用 `--spring.rabbitmq.host=...` 覆盖 |
| `spring.servlet.multipart.max-file-size` / `max-request-size` | `1MB` / `20MB` | 单文件上传超限时调整 |
| `auth.jwt.secret` | `${JWT_SECRET:resbox-local-dev-secret-...}` | **生产环境必须通过环境变量 `JWT_SECRET` 覆盖（≥32 字符）** |
| `logging.file.name` | `logs/resbox.log` | 相对启动时的工作目录 |

> ⚠️ 切勿把含真实 AK/SK、邮箱授权码、API Key 的 `application-config.yml` 提交到代码仓库。

---

### 4.6 第四步：构建后端

先确认构建环境使用的是 JDK 25：

```powershell
java -version   # 应显示 25.x
mvn -v         # 其中 Java version 应为 25.x
```

**方式一：命令行打包（Windows PowerShell 示例）**

```powershell
# 若未配置 JAVA_HOME，先指向本机 JDK 25 安装目录
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"     # 按实际路径修改
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

mvn -f res-box后端/pom.xml -DskipTests package
```

Linux / macOS：

```bash
export JAVA_HOME=/path/to/jdk-25
export PATH="$JAVA_HOME/bin:$PATH"
mvn -f res-box后端/pom.xml -DskipTests package
```

打包成功后生成可执行 Jar：

```
res-box后端/res-box-starter/target/res-box-starter-0.0.1-SNAPSHOT.jar
```

**方式二：IntelliJ IDEA**

1. `File → Open` 选择 `res-box后端/pom.xml`，以 Maven 工程打开；
2. `Project SDK` 与 `Maven Runner JRE` 均选择 JDK 25，等待 Maven 依赖加载完成；
3. 直接运行 `com.resbox.starter.ResBoxStarterApplication`，或执行 Maven `package` 生成 Jar。

> 打包前请确认 `res-box-starter/src/main/resources/application-config.yml` 已按 4.5 填好，它会被打进 Jar 的 `BOOT-INF/classes/` 中。

---

### 4.7 第五步：启动后端

```powershell
cd res-box后端
java -jar res-box-starter\target\res-box-starter-0.0.1-SNAPSHOT.jar
```

Linux / macOS：

```bash
cd res-box后端
java -jar res-box-starter/target/res-box-starter-0.0.1-SNAPSHOT.jar
```

启动成功时控制台会出现 Spring Boot Banner、`Tomcat started on port 8080` 等日志，运行日志同时写入 `res-box后端/logs/resbox.log`（按启动时工作目录解析）。

常用启动参数示例：

```powershell
# 改端口 / 覆盖 RabbitMQ 地址 / 指定 JWT 密钥
java -jar res-box-starter\target\res-box-starter-0.0.1-SNAPSHOT.jar `
  --server.port=8080 `
  --spring.rabbitmq.host=127.0.0.1

$env:JWT_SECRET = "replace-with-a-random-string-at-least-32-chars"
java -jar res-box-starter\target\res-box-starter-0.0.1-SNAPSHOT.jar
```

后台运行（Linux 服务器）：

```bash
nohup java -jar res-box-starter/target/res-box-starter-0.0.1-SNAPSHOT.jar > logs/console.out 2>&1 &
```

Windows 后台运行（PowerShell）：

```powershell
Start-Process -FilePath "java" `
  -ArgumentList "-jar", "res-box-starter\target\res-box-starter-0.0.1-SNAPSHOT.jar" `
  -WorkingDirectory (Get-Location) `
  -RedirectStandardOutput "logs\console.out.log" `
  -RedirectStandardError "logs\console.err.log" `
  -WindowStyle Hidden
```

---

### 4.8 第六步：验证部署

1. 确认端口监听：

```powershell
Get-NetTCPConnection -State Listen -LocalPort 8080
```

2. 调用公开接口（无需登录，返回 JSON 且 `"code":1` 即正常）：

```powershell
Invoke-RestMethod "http://localhost:8080/api/resource/list?pageNum=1&pageSize=10"
Invoke-RestMethod "http://localhost:8080/api/resource/category/list"
```

3. （可选）注册并登录一个测试账号：

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/user/register?username=test&password=test123456"
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/user/login?username=test&password=test123456"
```

4. 查看日志，确认无持续报错：

```powershell
Get-Content res-box后端\logs\resbox.log -Tail 50
```

---

### 4.9 对接前端（联调）

| 前端 | 目录 | 开发端口 | 说明 |
|---|---|---|---|
| 用户端 | `res-box前端/res-box` | `5174` | Vite 已配置 `/api` → `http://localhost:8080` |
| 管理端 | `res-box管理端/res-box-admin` | `5173` | 同上 |

```powershell
cd res-box前端\res-box; npm install; npm run dev
cd res-box管理端\res-box-admin; npm install; npm run dev
```

后端 CORS 白名单为 `http://localhost:5174`、`http://localhost:5173`、`http://localhost:80` 及两个线上域名（见 `MVCConfig`），**不含 `127.0.0.1`**，浏览器请使用 `http://localhost:5174` / `http://localhost:5173` 访问。

---

### 4.10 停止服务

```powershell
# 停止后端：前台运行按 Ctrl+C；后台运行则结束 8080 端口的 java 进程
Get-NetTCPConnection -State Listen -LocalPort 8080 | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }

# 停止中间件（保留数据卷）
docker compose -f deploy/docker-compose.yml down

# 停止并清空中间件数据（慎用）
docker compose -f deploy/docker-compose.yml down -v
```

---

## 五、生产部署建议

1. **JWT 密钥**：务必通过环境变量设置 `JWT_SECRET`（≥32 字符），不要使用默认开发值。
2. **配置文件**：`application-config.yml` 仅保留在服务器本地，权限最小化，不提交 Git。
3. **反向代理**：使用 Nginx 等统一监听 443，将 `/api` 反向代理到 `127.0.0.1:8080`；如前端部署域名变化，同步修改 `MVCConfig` 中的 CORS 白名单。
4. **中间件**：生产环境为 MySQL / Redis / RabbitMQ 设置强密码并通过内网访问；Redis 建议设置 `requirepass`（当前默认配置无密码）。
5. **进程守护**：使用 `systemd` 或容器托管后端 Jar，日志按 `logs/resbox.log` 采集轮转（默认单文件 10MB）。
6. **上传限制**：默认单文件 1MB、单请求 20MB，可按业务在 `application.yml` 中调整。
7. **当前不涉及 Nacos / 网关**：单体部署无需启动 Nacos，前端请求直接打到后端 `8080`。

---

## 六、常见问题排查

| 现象 | 可能原因 | 处理方式 |
|---|---|---|
| 启动报 `Could not resolve placeholder 'mysql.url'`（或 `redis.*` / `aliyun.*` / `mail.*` / `chat-model.*`） | 未创建 `application-config.yml`，或文件未在 `res-box-starter/src/main/resources/` 下 | 按 4.5 补全配置后重新打包 |
| 启动报 `Port 8080 was already in use` | 8080 被占用 | 结束占用进程，或 `--server.port=9090` |
| `docker compose up` 报端口已被占用 | 本机已有 MySQL/Redis/RabbitMQ 占用了 3306/6379/5672 | 停掉已有容器，或修改 `deploy/docker-compose.yml` 的宿主机端口并同步改配置 |
| `Access denied for user 'root'` / `Unknown database 'res_box'` | 连到了本机其他 MySQL，或 compose 尚未 healthy | 确认 3306 归属（`docker ps`），等待容器健康后重试 |
| `Connection refused: localhost:6379` | Redis 未启动 | `docker compose -f deploy/docker-compose.yml up -d redis` |
| RabbitMQ `NOT_ALLOWED` / `vhost not found` / 认证失败 | vhost `/vhost-res-box` 或账号 `admin/123456` 不存在 | 使用 compose 的 RabbitMQ，或在自建 MQ 中创建同款 vhost/账号，或修改 `application.yml` 中对应配置 |
| 关键词搜索报错或搜不到 | 缺少 `resource.title` 的 ngram 全文索引 | 确认已完整导入 `res-box后端/docs/mysql-schema.sql`（`SHOW INDEX FROM resource` 应能看到 `ft_title`） |
| 图片上传/显示异常 | OSS 配置错误或预签名过期 | 核对 `aliyun.oss.*`；预签名默认 60 秒有效，页面停留过久刷新即可 |
| 上传报 `MaxUploadSizeExceededException` | 超过单文件 1MB / 单请求 20MB | 压缩图片或调整 `application.yml` 的 multipart 配置 |
| AI 审核不生效 / 出现告警记录 | 大模型 Key 无效、额度耗尽或网络不通 | 查看 `logs/resbox.log` 与数据库 `alarm` 表、`ai_review` 表；检查 `chat-model` 配置 |
| 接口返回 `{"code":429}` | 触发 IP / 用户维度限流（300 次/60 秒） | 稍后重试；该响应**不代表登录失效**，不会清除 token |
| 浏览器跨域报错 | 用 `127.0.0.1` 访问前端，不在 CORS 白名单 | 改用 `http://localhost:5174` / `http://localhost:5173`，或调整 `MVCConfig` |
| 告警邮件未发送 | SMTP 配置错误或邮箱未开启授权码 | 核对 `mail.*`（端口 465 需 SSL 与授权码）；失败记录保留在 `alarm` 表等待下轮重试 |

日志位置：默认 `<启动目录>/logs/resbox.log`（在 `res-box后端` 目录启动即 `res-box后端/logs/resbox.log`）；也可以通过 `--logging.file.name=...` 指定。

---

## 七、相关文档

- 数据库建库建表脚本：[`docs/mysql-schema.sql`](docs/mysql-schema.sql)
- 后端接口与数据模型：[`docs/backend-map.md`](../docs/backend-map.md)
- 微服务化设计方案（规划）：[`docs/microservice-design.md`](../docs/microservice-design.md)
- 文件结构优化方案：[`docs/backend-structure-optimization.md`](../docs/backend-structure-optimization.md)

## License

MIT License