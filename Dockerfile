# ResBox 后端运行镜像（纯环境变量版）
# 镜像只负责“运行”，编译交给 CI / 本地 mvn 完成（先编译、再打包成镜像）。
# 构建前必须存在：res-box-starter/target/res-box-starter-0.0.1-SNAPSHOT.jar
#
# 本地手动构建：
#   mvn -B -DskipTests package
#   docker build -t <dockerhub用户名>/resbox-backend:latest .
#
# 运行所需环境变量见 .env.example，全部通过容器环境注入，不再挂载任何配置文件。
ARG BASE_IMAGE=eclipse-temurin:25-jre-noble
FROM ${BASE_IMAGE}

LABEL org.opencontainers.image.title="resbox-backend" \
      org.opencontainers.image.description="ResBox 资源分享站后端（Spring Boot 4 + JDK 25，单体多模块）" \
      org.opencontainers.image.source="https://gitee.com/liang-weijun-9527/res-box-backend" \
      org.opencontainers.image.licenses="MIT"

ENV TZ=Asia/Shanghai \
    LANG=C.UTF-8 \
    APP_HOME=/app \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseG1GC -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"

# curl 供 HEALTHCHECK 使用；其余保持最小化
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 resbox \
    && useradd --uid 10001 --gid 10001 --create-home --shell /bin/bash resbox

WORKDIR /app

# 只把已编译好的可执行 Jar 拷进镜像，不在镜像里再做一次 Maven 构建
ARG JAR_FILE=res-box-starter/target/res-box-starter-0.0.1-SNAPSHOT.jar
COPY --chown=resbox:resbox ${JAR_FILE} /app/app.jar

# 运行日志目录（application.yml 里 logging.file.name=logs/resbox.log）
RUN mkdir -p /app/logs && chown -R resbox:resbox /app

USER resbox

EXPOSE 8080

# 该接口会走 MySQL，能反映“进程 + 数据源”都就绪；DB 未就绪时会短暂 unhealthy，不影响重启策略
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=5 \
    CMD curl -fsS http://127.0.0.1:8080/api/resource/category/list || exit 1

# 配置全部来自环境变量（application.yml 已改为直接读 env），不需要任何挂载文件
ENTRYPOINT ["/bin/sh", "-c", "exec java ${JAVA_OPTS} -jar /app/app.jar \"$@\"", "--"]
