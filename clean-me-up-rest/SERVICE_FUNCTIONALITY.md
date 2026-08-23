# Clean Me Up service guide

This guide explains the behavior behind the email API so engineers can quickly reason about
delivery, retries, status, and operational limits.

## At a glance

| Concern | Behavior |
|---|---|
| Acceptance | `POST /v1/emails` validates the request and returns `202 Accepted` once the local executor accepts it. |
| Deduplication | The required `Idempotency-Key` maps to one email ID for its lifetime. Repeated keys do not queue another delivery. |
| Delivery | A bounded background executor invokes the legacy SMTP adapter. `202` does not mean the email was delivered. |
| Status | `GET /v1/emails/{id}` reports `QUEUED`, `PROCESSING`, `DELIVERED`, or `FAILED`. |
| Persistence | Queue contents, delivery state, and idempotency mappings are in memory only. |

## Request flow

```text
POST /v1/emails + Idempotency-Key
        |
        v
validate request -> reserve status record -> submit to bounded executor -> 202 + email ID
                         |                         |
                         | duplicate key           v
                         +-------------------> return original ID
                                                   |
                                                   v
                                       PROCESSING -> legacy SMTP adapter
                                                   |                 |
                                                   v                 v
                                              DELIVERED           FAILED
```

The `X-Request-Id` response header is created at the HTTP boundary and is copied into the
background delivery task's logging context.

## API behavior

### Send an email

`POST /v1/emails` requires a JSON email body and an `Idempotency-Key` request header. The key must
identify one logical email operation, including when a client retries after a timeout.

| Result | Meaning |
|---|---|
| `202 Accepted` | The request is already known or was accepted by the local executor. The body contains its email ID and current status. |
| `400 Bad Request` | The header is missing, JSON is malformed, or the email body violates validation constraints. |
| `429 Too Many Requests` | The executor queue is full. The reservation is removed, so the same key can be retried later. |

`202` confirms local queue acceptance only. It is not a delivery receipt.

### Look up delivery state

`GET /v1/emails/{id}` returns the stored ID and current status. Unknown, evicted, or expired IDs
return `404 Not Found`.

| Status | Meaning |
|---|---|
| `QUEUED` | The executor has not begun delivery. |
| `PROCESSING` | A worker is invoking the SMTP adapter. |
| `DELIVERED` | The adapter call completed without a runtime exception. |
| `FAILED` | The adapter threw a runtime exception. The failure is logged and not retried. |

## Idempotency and status storage

`EmailStatusStore` maintains two synchronized, in-memory indexes:

| Index | Purpose |
|---|---|
| Idempotency key → email ID | Ensures duplicate submissions return the same ID. |
| Email ID → status entry | Supports status lookups and lifecycle changes. |

An idempotency key is not tied to a payload hash. Reusing a key with a different payload still
returns the original email ID and does not send the new payload. Generate a new UUID for every new
logical email, and reuse it only when retrying that same operation.

Entries expire after the configured TTL. If the record limit is reached first, the oldest inserted
entry is evicted. Both eviction paths remove the idempotency mapping as well, allowing that key to
be used again afterward.

## Queueing and delivery

`EmailHandler` translates the API request into the legacy `SmtpEmail` structure, including the
configured SMTP credentials, then submits a task to `emailExecutor`.

- The executor has a fixed worker count and a bounded waiting queue.
- A full queue yields `429`; no failed reservation is retained.
- Workers propagate the request ID to their logging context.
- The legacy support adapter is invoked once per accepted task. There are no application-level
  retries, backoff, or durable dead-letter handling.

## Configuration

| Property / environment variable | Default | Effect |
|---|---:|---|
| `SMTP_USERNAME` | required | Legacy SMTP payload username. |
| `SMTP_PASSWORD` | required | Legacy SMTP payload password. |
| `EMAIL_EXECUTOR_WORKERS` | `1` | Number of concurrent delivery workers. |
| `EMAIL_QUEUE_CAPACITY` | `100` | Waiting deliveries before `429` is returned. |
| `EMAIL_SHUTDOWN_AWAIT_SECONDS` | `30` | Graceful-shutdown wait for queued work. |
| `EMAIL_STATUS_TTL_HOURS` | `24` | Lifetime of delivery and idempotency records. |
| `EMAIL_STATUS_MAX_RECORDS` | `10000` | Maximum number of stored records. |

## Observability and security

- `RequestIdFilter` assigns every request an `X-Request-Id` UUID and makes it available to logs as
  `requestId` in MDC. Delivery logs retain this context.
- `JwtValidationFilter` is deliberately non-enforcing. It recognizes a Bearer header and exposes
  an explicitly unverified request context, but it does not validate signatures, expiry, issuer,
  claims, or authorization.
- Swagger UI documents the API at `/swagger-ui.html`; the OpenAPI document is at `/v3/api-docs`.
- Actuator exposes `health` and `info` under `/actuator`.

## Operational boundaries

- A process restart loses queued emails, statuses, and idempotency records.
- Multiple service instances do not share idempotency or status state; a key can be accepted by
  more than one instance.
- `DELIVERED` means the legacy adapter completed successfully, not that a downstream mail server
  or recipient confirmed receipt.
- Use a durable queue, shared idempotency store, and a real retry/dead-letter policy before
  relying on this service for stronger delivery guarantees.

## Code map

| Component | Responsibility |
|---|---|
| `EmailController` | HTTP contract and status-code mapping. |
| `EmailHandler` | Deduplication orchestration, queue submission, and delivery lifecycle. |
| `EmailStatusStore` | In-memory ID, idempotency, TTL, and eviction management. |
| `SmtpConfig` | SMTP adapter and executor construction. |
| `RequestIdFilter` | Correlation ID creation and MDC lifecycle. |
| `JwtValidationFilter` | Non-enforcing JWT integration scaffold. |
