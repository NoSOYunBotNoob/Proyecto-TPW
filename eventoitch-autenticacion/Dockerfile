# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /workspace/target/*-SNAPSHOT.jar /app/app.jar

ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 7072

ENTRYPOINT ["sh", "-c", "exec java -Xms128m -Xmx384m -Dserver.port=${SERVER_PORT:-${PORT:-7072}} -jar /app/app.jar"]
