
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .

RUN mvn clean package  -DskipTests

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /app/target/*.jar app_api-got.jar

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app_api-got.jar"]
