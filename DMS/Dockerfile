ARG BASE_JDK_IMAGE=eclipse-temurin:25-jdk-alpine
ARG BASE_JRE_IMAGE=eclipse-temurin:25-jre-alpine

# ==============================================================================
# Build stage: compile and package DMS using the pinned Maven Wrapper and JDK 25
# ==============================================================================
FROM ${BASE_JDK_IMAGE} AS build

WORKDIR /workspace

RUN apk add --no-cache curl unzip

# Copy Maven wrapper and POM first to leverage Docker layer caching for dependencies
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Normalize potential Windows CRLF line endings on mvnw before executing
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw \
    && ./mvnw dependency:go-offline -B

COPY src/ src/

# Package executable fat JAR (tests are run in CI / quality gate prior to image build)
RUN ./mvnw package -DskipTests -B

# ==============================================================================
# Runtime stage: minimal JRE 25 image running as an unprivileged user
# ==============================================================================
FROM ${BASE_JRE_IMAGE} AS runtime

WORKDIR /app

# Create non-root user and real (non-symlink) directories for local storage and JSON logs
RUN addgroup -S dms -g 10001 \
    && adduser -S -D -H -u 10001 -G dms dms \
    && mkdir -p /app/storage/dms /app/logs \
    && chown -R dms:dms /app

COPY --from=build --chown=dms:dms /workspace/target/dms-*.jar /app/app.jar

USER dms:dms

ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=8081 \
    DMS_STORAGE_ROOT=/app/storage/dms \
    APP_LOG_FILE=/app/logs/dms.json.log \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8081

VOLUME ["/app/storage/dms", "/app/logs"]

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD sh -c "wget -qO- http://127.0.0.1:${SERVER_PORT:-8081}/actuator/health/readiness > /dev/null || exit 1"

# Use exec so Java runs as PID 1 and receives SIGTERM directly for graceful shutdown
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
