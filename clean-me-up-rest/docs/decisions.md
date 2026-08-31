1. Assumptions
    1. Single-instance application
    2. AI use permitted for this task
2. Architecture
    1. Retain synchronous implementation and offload retry responsibility to clients.
        1. Cons: Slow SMTP send & timeouts propagated to client
        2. Pros: Much simpler - no need to keep email state, notify client on success, no additional infrastructural overhead via RabbitMQ container, publishers and listeners in code.
    2. Fault handling largely offloaded to client - retries and idempotency key management 
    3. Use Java 25 + Spring Boot 4.1 - upgraded within task parameters for latest stack
    4. Layered architecture - application is simple enough to use controller/service layers.
    5. No service-layer DTO implementation - unnecessary complexity for such an application.
    6. Use Adapter to wrap library instead of using it directly - separates service logic from library use
3. Tools and code gen
    1. Cursor
        1. Planning - Opus 4.8, 300k context, high effort
        2. Implementation - Auto or Sonnet 5, 300k context, high effort
    2. Lombok - omitted due to use controversy. Application simple enough to allow some boilerplate.
    3. Mapstruct - not required
4. Data Integrity
    1. No database implementation - no justification to persist data at this point
    2. No RabbitMQ - too many unknown requirements to justify the added complexity in this task. See 2.1.
    3. Idempotency keys — **deferred (not implemented)**. 
        1. In-memory cache of `Idempotency-Key` header + full response. Retry and idempotency key management remain client responsibilities. 
        2. If implemented later: in-memory cache only viable for single-instance applications; Redis for multi-pod deployments.
        3. In-memory cache OOM with too many requests — retention policy definition out of scope for this task.
5. API
    1. Use @RestController to avoid having to annotate response type with @ResponseBody
    2. Switch GET to POST to better communicate the idea that we're 'creating' something.
        1. Omit location response header - message ID would be created in a more complex system, no point generating one for the sake of one header.
    3. Prefix with /api/v1 to separate from actuator/documentation/resource/etc. endpoints and allow for endpoint versioning.
        1. POST /api/v1/emails
    4. Use a request DTO for the controller/API layer. Success response is `201 Created` with an empty body.
    5. Add Spring field-level validations for request inputs.
6. Security
    1. Public-facing API protected by API keys. They should be provided via X-API-Key header.
    2. API keys defined as a secret configuration property to avoid complexity of DB management. See 9.3 for secret handling.
    3. Global endpoint rate limiting on POST /api/v1/emails via Resilience4j @RateLimiter (in-memory, per JVM)
        1. Should be implemented with custom per-api key filter for client fairness. Deferred due to time constraints.
7. Error Handling
    1. Implement custom exception classes, including for library failures (we imagine that the library will evolve independently and may start failing at some point).
    2. Use @ControllerAdvice to catch and log exceptions.
    3. RFC 9457 `ProblemDetail` responses with `application/problem+json`.
        1. Some code duplication accepted - exception count not high enough to justify more complex abstractions and mappings
8. Testing
    1. Use JUnit + Mockito for unit tests
    2. MockMvc for controller tests
    3. Checkstyle enforced on the Maven `validate` phase
9. Configuration
    1. Application.yml to hold config data.
    2. Test profile defined as application-test.yml for testing data.
    3. Secrets kept as environment variables, not committed in repo. In production should be via CD Pipelines/K8s Secrets/Spring Cloud Config/Hashicorp Vault
10. Documentation
    1. This document providing reasoning for choices made during application development 
    2. Springdoc-openapi(Swagger) for endpoint documentation
    3. Javadoc for class/method documentation
    4. Additional documentation omitted intentionally - application is not complex enough.
11. Deployment/CI/CD
    1. Dockerfile at repository root — multi-stage build (`maven:3.9-eclipse-temurin-25` → `eclipse-temurin:25-jre-jammy`); builds `clean-me-up-rest` with `-am` to include `clean-me-up-support`
    2. `docker-compose.yml` at repository root — builds and runs the REST service on port 8080; secrets via env vars or `.env`
    3. Branch-scoped GitHub Action for validate/build/test — not implemented
    4. No CD pipeline — no Artifactory/Github Container Registry or deployment environment provided in the task
12. Logging
    1. Retain logback as logging provider
    2. No logging of application secrets - usernames, passwords, etc.
        1. Means we cannot log toString() from SmtpEmail
    3. No logging of PII - email addresses, subjects or contents.
        1. Harder to provide legal justification for non-audit application logging of PII rather than work around this restriction in most cases
        2. Due to lack of infrastructure for this task, tracing back to a specific failing email would be virtually impossible. This is an accepted trade-off with the note that in a production environment we would have enough surrounding metadata for message identification without logging of any PII.
13. Monitoring — **deferred (not implemented)**
    1. Actuator + Micrometer considered but omitted to save time.
    2. No Grafana or metrics scraping — out of scope
