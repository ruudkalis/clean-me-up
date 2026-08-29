## Clean-me-up

A small REST service that accepts emails and delivers them through the legacy
library in **clean-me-up-support**. This document describes the refactored
solution: how it is structured, how to run it, and what was deliberately left
out.

> The legacy module **clean-me-up-support** is untouched, as required.

---

### 1. API

Base path: `/api/v1/emails` (versioned, JSON only).

#### `POST /api/v1/emails` — submit an email

```json
{
  "recipients": ["someone@example.com", "someone.else@example.com"],
  "subject": "Hello",
  "content": "Body of the email"
}
```

`202 Accepted`

```json
{ "messageId": "0c5e...", "status": "SENT" }
```

The email is **stored before the first delivery attempt**. If the transport is
down, the response is still `202` with `"status": "PENDING"` — the email is not
lost and will be retried in the background.

Send an optional **`Idempotency-Key`** header to make retrying the request safe:

| Situation | Response |
| --- | --- |
| First time the key is seen | `202 Accepted`, email is sent |
| Same key, same payload | `200 OK` with the original `messageId`, nothing sent again |
| Same key, different payload | `409 Conflict` |
| No key at all | Every request is a new email |

This is what lets a client recover from a lost response: without a key it has no
`messageId` to look up and no safe way to resend.

#### `POST /api/v1/emails/{messageId}/retry` — send a stored email again

For messages that used up their automatic retries (`FAILED`). Only the sending is
repeated — the payload comes from the database. Returns the same body as `GET`,
or `409 Conflict` if the email was already delivered.

#### `GET /api/v1/emails/{messageId}` — follow up on a submission

```json
{
  "messageId": "0c5e...",
  "status": "PENDING",
  "attempts": 2,
  "createdAt": "2026-01-01T10:00:00Z",
  "updatedAt": "2026-01-01T10:01:00Z",
  "nextAttemptAt": "2026-01-01T10:02:00Z",
  "lastError": "IllegalStateException: connection refused"
}
```

`GET /actuator/health` is exposed for orchestration.

#### Errors

Every failure — including the ones Spring MVC raises itself — returns the same body:

```json
{
  "timestamp": "2026-01-01T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/v1/emails",
  "violations": [{ "field": "subject", "message": "subject is required" }]
}
```

| Status | When |
| --- | --- |
| `400` | Validation failed, or the body could not be parsed |
| `404` | Unknown `messageId` or unknown path |
| `405` / `415` | Wrong method or content type |
| `409` | Idempotency key reused for a different email, or retry of a delivered email |
| `502` | Delivery failure that escaped the retry mechanism |
| `500` | Anything unforeseen (details are logged, never returned) |

---

### 2. Structure

Packages are small and cohesive: one shared `common` area, and one `email`
feature split by responsibility.

```
com.effcode.clean.me.rest
├── common
│   ├── aop            Pointcuts, exception-translation and timing aspects
│   ├── config         Clock and scheduling configuration
│   └── error          ApiError (+ builder), ApiErrorFactory, GlobalExceptionHandler
└── email
    ├── api            EmailController, EmailExceptionHandler
    │   └── dto        SendEmailRequest / SendEmailResponse / EmailStatusResponse
    ├── config         SmtpProperties, RetryProperties, SmtpConfiguration
    ├── domain         Email (+ builder), EmailReceipt, EmailStatus, DeliveryStatus
    ├── error          EmailDeliveryException, EmailNotFoundException
    ├── persistence    EmailMessage entity, EmailMessageRepository
    ├── service        EmailService + DefaultEmailService (orchestration)
    ├── submission     EmailSubmissionService, EmailFingerprint, MessageIdGenerator
    ├── delivery       EmailDeliveryService, EmailRetryScheduler
    └── transport      SmtpEmailSender, SmtpEmailBuilder (legacy adapter)
```

Layering rules that are actually followed:

* the **controller** only translates HTTP ⇄ domain,
* the **domain** knows nothing about JSON, JPA or the legacy library,
* the legacy `SmtpEmail` is only ever built in `SmtpEmailBuilder`,
* `common` never depends on `email` — feature-specific error mapping lives in
  `EmailExceptionHandler`, ordered ahead of the generic fallback.

#### What replaced the old code

| Before | After |
| --- | --- |
| Query parameters | Validated JSON body, versioned path |
| `@Autowired` fields | Constructor injection, `final` fields |
| Hand-written null/length checks in the handler | Declarative bean validation on the DTO |
| Hard-coded `"foo"` / `"secret"` | `SmtpProperties` bound from the environment |
| `boolean` return, `400` for every problem | Typed exceptions mapped to accurate statuses |
| String-concatenated logs, content logged | Parameterised logs, no personal data |
| Mutable `SmtpEmail` filled field by field | `SmtpEmailBuilder` (self-validating) |
| Fire and forget — a failure lost the email | Stored first, retried from the database |

---

### 3. Error handling with AOP

Two complementary mechanisms, so neither the controller nor the services contain
`try/catch` noise:

1. **`ServiceExceptionTranslationAspect`** (`@Around` on every `@Service` bean)
   turns the untyped exceptions of the legacy library into
   `EmailDeliveryException`. Exceptions that already carry meaning
   (`ApplicationException` subclasses) pass through untouched, as do
   `IllegalArgumentException`s so they can still be reported as `4xx`.
2. **`@RestControllerAdvice`** renders any exception as the single `ApiError`
   body: `EmailExceptionHandler` for the feature, `GlobalExceptionHandler` as the
   fallback.

`ServiceLoggingAspect` adds per-call timing at debug level.

---

### 4. Durable delivery and retries

The service uses a small **outbox**: submission and delivery are separate
transactions.

```
POST ─▶ EmailSubmissionService   ── stores EmailMessage (PENDING), commits ──▶ messageId
     ─▶ EmailDeliveryService     ── one attempt ──▶ SENT
                                                └▶ still PENDING + nextAttemptAt
                                                   (or FAILED once the budget is spent)

every 30s: EmailRetryScheduler ─▶ EmailDeliveryService for each due message
```

* A retry repeats **only the sending** — the payload comes from the database, so
  the client never resubmits anything.
* An `Idempotency-Key` is stored on the row under a unique constraint. Two
  concurrent requests with the same key are resolved by the constraint: the loser
  reads the winner's record back in a fresh transaction and returns its receipt.
* Backoff is exponential (`30s`, `60s`, `120s`, … capped at `30m`) over
  `max-attempts` attempts, then the message is marked `FAILED`.
* Delivery is idempotent (an already `SENT` message is never sent twice) and the
  entity carries a `@Version` column, so two instances sweeping at the same time
  cannot double-send.
* The database is H2 in-memory by default; point `DB_URL` at a real database to
  make the outbox survive a restart.

---

### 5. Configuration

Everything is environment-overridable; no secret is committed.

| Variable | Default | Meaning |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP port |
| `SMTP_USERNAME` / `SMTP_PASSWORD` | `foo` / `secret` | Transport credentials |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | in-memory H2 | Outbox database |
| `RETRY_ENABLED` | `true` | Turns the background sweep on or off |
| `RETRY_MAX_ATTEMPTS` | `5` | Attempts per email, first one included |
| `RETRY_SCAN_INTERVAL_MS` | `30000` | How often the sweep runs |
| `APP_LOG_LEVEL` | `info` | Level for `com.effcode.clean.me` |

Logging is Spring Boot's own (`logging.*` in `application.yml`); the hand-rolled
`logback.xml` is gone.

---

### 6. Running it

```bash
mvn clean verify                       # build + tests
mvn -pl clean-me-up-rest spring-boot:run

cp .env.example .env                   # then adjust
docker compose up --build              # container, non-root, with a health check
```

```bash
curl -X POST http://localhost:8080/api/v1/emails \
  -H 'Content-Type: application/json' \
  -d '{"recipients":["someone@example.com"],"subject":"Hello","content":"Body"}'
```

---

### 7. Tests

`mvn test` — **99 tests, all green.**

| Kind | What it covers |
| --- | --- |
| Unit | `Email` / `SmtpEmailBuilder` invariants, DTO validation rules, backoff maths, delivery state machine, retry sweep, orchestration, id generation, idempotent submission and payload fingerprinting |
| Aspect | `ServiceExceptionTranslationAspect` on a real AspectJ proxy: translate, do not double-wrap, let domain exceptions through |
| Web slice | `@WebMvcTest`: status codes, JSON contract, validation violations, `404`/`405`/`415`/`502`/`500` mapping |
| Integration | `@SpringBootTest` over real HTTP + database: send, look up status, keep a failed email pending, **retry only the sending**, give up after the budget, de-duplicate by `Idempotency-Key` (including two genuinely concurrent requests), manual retry, and the error paths |

The test profile (`application-test.yml`) shortens the backoff and drives the
retry sweep explicitly, so nothing depends on wall-clock timing.

---

### 8. Left behind (deliberately)

* **Schema migrations.** Hibernate `ddl-auto: update` on H2 is fine for the
  exercise; a real deployment wants Flyway or Liquibase and a real database.
* **Security.** The endpoint is open. It needs authentication/authorisation, rate
  limiting and a body-size limit before it faces the internet.
* **API documentation.** No OpenAPI/springdoc yet — the contract lives in this
  file and in the tests.
* **Monitoring.** Only `health` and `info` are exposed. Delivery counters
  (submitted / sent / failed / retried) as Micrometer metrics would be the next
  step, plus tracing ids in the logs (MDC).
* **Idempotency key expiry.** Keys live as long as their message; production
  would expire them (commonly 24h) and scope them per client, which needs
  authentication first.
* **Operational endpoints.** There is a manual retry, but no "cancel" endpoint
  and no paging over stored messages.
* **CI/CD.** No pipeline definition; the Docker build is the only automation.
* **Scaling the sweep.** The `@Version` column prevents double sends, but a large
  cluster would want `SELECT … FOR UPDATE SKIP LOCKED` or a real queue.
* **Attachments, HTML bodies, per-recipient results.** The legacy transport
  reports nothing back, so an email is either handed over or not.
