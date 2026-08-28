# ---------- build stage ----------
FROM maven:3.8.6-openjdk-8-slim AS build

WORKDIR /workspace

# Copy the POMs first so the dependency layer is cached across source changes.
COPY pom.xml ./
COPY clean-me-up-support/pom.xml clean-me-up-support/
COPY clean-me-up-rest/pom.xml clean-me-up-rest/
RUN mvn -B -pl clean-me-up-rest -am dependency:go-offline

COPY clean-me-up-support/src clean-me-up-support/src
COPY clean-me-up-rest/src clean-me-up-rest/src
RUN mvn -B -pl clean-me-up-rest -am clean package

# ---------- runtime stage ----------
FROM eclipse-temurin:8-jre-alpine

# Never run the service as root.
RUN addgroup -S app && adduser -S -G app app

WORKDIR /app
COPY --from=build /workspace/clean-me-up-rest/target/clean-me-up-rest-*.jar app.jar
RUN chown -R app:app /app

USER app
EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD wget --quiet --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
