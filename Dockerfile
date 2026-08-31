# Build the REST module and its support dependency from the multi-module repo root.
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build

COPY pom.xml .
COPY clean-me-up-rest clean-me-up-rest
COPY clean-me-up-support clean-me-up-support

RUN mvn -B -pl clean-me-up-rest -am package -DskipTests

FROM eclipse-temurin:25-jre-jammy AS runtime
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
USER app:app

COPY --from=build /build/clean-me-up-rest/target/clean-me-up-rest-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
