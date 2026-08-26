# syntax=docker/dockerfile:1

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY clean-me-up-rest/target/clean-me-up-rest-0.0.1-SNAPSHOT.jar app.jar

ENV JAVA_TOOL_OPTIONS="-XX:InitialRAMPercentage=25.0 -XX:MaxRAMPercentage=50.0"

USER 10001
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=20s --retries=3 \
  CMD wget -q -O /dev/null http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar > /dev/null"]
