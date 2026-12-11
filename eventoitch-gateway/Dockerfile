# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/eventoitch-gateway-0.0.1-SNAPSHOT.jar /app/app.jar

ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java -Xms128m -Xmx384m -Dserver.port=${PORT:-${SERVER_PORT:-8080}} -jar /app/app.jar"]
