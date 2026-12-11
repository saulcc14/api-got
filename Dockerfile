# Etapa 1: compila el JAR dentro del contenedor (no requiere Java ni Maven en la máquina)
FROM maven:3.9-eclipse-temurin-21 AS build
ARG PROFILE=prod
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline -P${PROFILE}
COPY src ./src
RUN mvn -B -q package -DskipTests -P${PROFILE}

# Etapa 2: imagen de ejecución mínima, como ms-header (temurin 21 JRE alpine)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app \
    && mkdir -p /app/storage /app/logs && chown -R app:app /app
COPY --from=build /build/target/api-got-*.jar app_api-got.jar
USER app
ENV LOG_PATH=/app/logs \
    STORAGE_PATH=/app/storage \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=5 \
    CMD wget -qO- http://localhost:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app_api-got.jar"]
