# clean-me-up-rest

Refactored REST facade over the legacy `clean-me-up-support` email library. The support module is unchanged; all work is in this module.

For architecture rationale and trade-offs, see [docs/decisions.md](docs/decisions.md).

## Stack

- Java 25
- Spring Boot 4.1.1
- Jakarta Validation, Resilience4j (rate limiting), springdoc-openapi (Swagger UI)

## API

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/emails` | Send an email synchronously |

**Request body** (`application/json`):

```json
{
  "adr": "user@example.com",
  "subject": "Hello",
  "content": "Message body"
}
```

Field `adr` matches the legacy library naming. Validation: required fields, `@Email` on recipient, subject max 998 chars (RFC 5322), content max 65 000 chars.

**Responses:**

| Status | Meaning |
|--------|---------|
| `201` | Email accepted for delivery |
| `400` | Validation failure or malformed JSON (`application/problem+json`) |
| `401` | Missing or invalid API key |
| `429` | Rate limit exceeded |
| `502` | SMTP / library delivery failure |
| `500` | Unexpected server error |

When security is enabled, send a valid key in the `X-API-Key` header.

## Configuration

Secrets are read from environment variables (not committed):

| Variable | Purpose |
|----------|---------|
| `SMTP_USERNAME` | SMTP account username |
| `SMTP_PASSWORD` | SMTP account password |
| `API_KEYS` | Comma-separated list of valid API keys |

Example:

```bash
export SMTP_USERNAME=your-user
export SMTP_PASSWORD=your-password
export API_KEYS=key-one,key-two
```

Alternatively, use a local (gitignored) `application-local.yml` with the same property paths as `application.yml`.

Other settings live in `application.yml`:

- **Security:** `api.security.enabled` (default `true`), `permitted-path-prefixes` for unauthenticated paths (OpenAPI/Swagger)
- **Rate limiting:** Resilience4j `sendEmail` instance — 10 requests per second globally, fail-fast (`timeout-duration: 0`)

## Run locally

From the repository root:

```bash
mvn -pl clean-me-up-rest spring-boot:run
```

Or from this module:

```bash
mvn spring-boot:run
```

**Swagger UI:** [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)  
**OpenAPI spec:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Swagger paths are permitted without an API key. Use **Authorize** in Swagger UI to set `X-API-Key` when calling protected endpoints.

## Docker

Build from the repository root:

```bash
docker build -t clean-me-up-rest .
```

Run (required env vars must be set):

```bash
docker run --rm -p 8080:8080 \
  -e SMTP_USERNAME=your-user \
  -e SMTP_PASSWORD=your-password \
  -e API_KEYS=key-one \
  clean-me-up-rest
```

Or with Compose (reads `SMTP_USERNAME`, `SMTP_PASSWORD`, and `API_KEYS` from the shell or a `.env` file in the repo root):

```bash
export SMTP_USERNAME=your-user
export SMTP_PASSWORD=your-password
export API_KEYS=key-one

docker compose up --build
```

Stop and remove the container:

```bash
docker compose down
```

## Build and test

From the repository root:

```bash
mvn -pl clean-me-up-rest verify
```

This runs Checkstyle (validate phase) and 29 unit/slice tests. Tests use the `test` profile (`application-test.yml`): security disabled, dummy SMTP credentials, relaxed rate limit.

## Structure

```
com.effcode.clean.me.rest
├── api/              REST controller and request DTOs
├── service/          Business logic (library-agnostic)
├── adapter/          Wraps clean-me-up-support SMTP handler
├── config/           @ConfigurationProperties, OpenAPI
├── security/         API key filter and registration
└── error/            GlobalExceptionHandler, domain exceptions
```

## What was delivered

- Layered architecture with an adapter isolating the legacy library
- `POST /api/v1/emails` with validated `EmailRequest` DTO
- RFC 9457 error responses via `GlobalExceptionHandler` (`application/problem+json`)
- API key authentication (`X-API-Key`), constant-time comparison, configurable permitted paths
- Global rate limiting on the send endpoint (Resilience4j)
- Externalized configuration; secrets via env vars
- Dockerfile and docker-compose (Java 25) at repository root
- Logging policy: no PII or credentials in application logs
- springdoc-openapi documentation and annotated controller/DTO schemas
- Javadoc on all public types (class-level; method-level on service/adapter interfaces)
- JUnit/Mockito unit tests, `@WebMvcTest` for HTTP mapping and validation, targeted `@SpringBootTest` for rate limiting and OpenAPI

## Not Implemented/Left Behind

| Item | Notes                                                                       |
|------|-----------------------------------------------------------------------------|
| **Actuator / Micrometer monitoring** | Considered but dropped due to time constraint                               |
| **GitHub Actions CI** | Not implemented                                                             |
| **Idempotency (`Idempotency-Key` header)** | Considered but dropped due to time constraint                               |
| **Per-API-key rate limiting** | Only global limit implemented. Custom filter dropped due to time constraint |
| **Production Swagger disable** | springdoc enabled in all profiles; disable via `springdoc.*.enabled=false` in prod if needed |

## Known limitations

- **Legacy library stdout:** `clean-me-up-support` may print full email objects to standard output. This cannot be fixed from the REST module without changing the support library.
- **Synchronous SMTP:** Send latency and timeouts are propagated to the client; no async queue or retry in this service.
- **Single-instance assumptions:** In-memory rate limiting; no shared cache or idempotency store.
