FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml ./
RUN mvn -q dependency:go-offline

COPY src src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -S supportagent && adduser -S supportagent -G supportagent

COPY --from=build /workspace/target/support-agent-*.jar app.jar

RUN chown -R supportagent:supportagent /app

USER supportagent

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
