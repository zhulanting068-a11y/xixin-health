# 熙心健康体检 · 云端部署镜像
# 适用：Render 免费 Web Service（Docker 运行时，512MB 内存），也可用于任意支持 Docker 的云服务器
# 镜像内已包含：Spring Boot 后端 + 静态后台页（/doctor.html、/admin.html、/） + Vue 医生工作台（/web）
FROM eclipse-temurin:17-jre

WORKDIR /app
COPY app.jar /app/app.jar

# 免费实例内存仅 512MB：限制堆/元空间/线程栈，使用 SerialGC 降低额外开销
ENV JAVA_OPTS="-Xms64m -Xmx256m -XX:MaxMetaspaceSize=96m -XX:ReservedCodeCacheSize=32m -Xss512k -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8"

# Render 会注入 PORT（默认 10000），容器必须监听该端口；本地 docker run 未指定时回退 8091
ENV PORT=8091
EXPOSE 8091

CMD ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar --server.port=${PORT}"]
