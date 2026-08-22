# Clean Me Up REST

Spring Boot facade around the legacy email implementation in `clean-me-up-support`.
The legacy module is treated as an external dependency and is not modified.

## API

Send an email using:

```http
POST /v1/emails
Content-Type: application/json
Authorization: Basic <credentials>
```

Example request:

```json
{
  "receivers": [
    "first@example.com",
    "second@example.com"
  ],
  "subject": "Example subject",
  "body": "Example body"
}
```

Example using `curl`:

```bash
curl -u "$EMAIL_API_USERNAME:$EMAIL_API_PASSWORD" \
  -H "Content-Type: application/json" \
  -d '{
    "receivers": ["receiver@example.com"],
    "subject": "Example subject",
    "body": "Example body"
  }' \
  http://localhost:8080/v1/emails
```

Responses:

| Status | Meaning |
|---|---|
| `202 Accepted` | The request passed validation and was accepted by the local executor. It does not guarantee delivery. |
| `400 Bad Request` | The JSON is malformed or the email request violates the request policy. |
| `401 Unauthorized` | Authentication is absent or invalid. |
| `429 Too Many Requests` | The authenticated client exceeded its rate limit or the executor queue is full. |

## Security

The API uses stateless HTTP Basic authentication. Credentials are supplied through environment
variables and the configured password must contain at least 16 characters.

HTTP Basic credentials must only be transported over HTTPS. TLS enforcement and termination are
the responsibility of the deployment ingress or reverse proxy.

Rate limiting uses an in-memory token bucket for each authenticated principal. A rejected request
returns `429 Too Many Requests` with a `Retry-After` header.

## Processing and retries

Validated requests are copied into an immutable legacy payload and submitted to a bounded local
executor. When the legacy sender throws a runtime exception, delivery is retried using randomized
exponential backoff.

After all attempts are exhausted, the request is passed to `EmailDeliveryFailureHandler`. The
current `LoggingEmailDeliveryFailureHandler` records only the attempt count, receiver count, and
exception; it does not log the message body or receiver addresses.

## Configuration

Required environment variables:

| Variable | Description |
|---|---|
| `EMAIL_API_USERNAME` | HTTP Basic username used by API clients. |
| `EMAIL_API_PASSWORD` | HTTP Basic password; minimum length is 16 characters. |
| `SMTP_USERNAME` | Username passed to the legacy SMTP payload. |
| `SMTP_PASSWORD` | Password passed to the legacy SMTP payload. |

Optional environment variables:

| Variable | Default | Description |
|---|---:|---|
| `EMAIL_API_REQUESTS_PER_MINUTE` | `60` | Token refill rate for each authenticated principal. |
| `EMAIL_API_BURST_CAPACITY` | `20` | Maximum immediately available requests per principal. |
| `EMAIL_RETRY_MAX_ATTEMPTS` | `3` | Total delivery attempts, including the initial attempt. |
| `EMAIL_RETRY_INITIAL_DELAY_MILLIS` | `250` | Initial retry delay in milliseconds. |
| `EMAIL_RETRY_MULTIPLIER` | `2.0` | Exponential delay multiplier. |
| `EMAIL_RETRY_MAX_DELAY_MILLIS` | `5000` | Maximum retry delay in milliseconds. |
| `EMAIL_EXECUTOR_POOL_SIZE` | profile-specific | Number of delivery worker threads. |
| `EMAIL_EXECUTOR_QUEUE_CAPACITY` | profile-specific | Maximum number of waiting email requests. |
| `EMAIL_EXECUTOR_SHUTDOWN_AWAIT_SECONDS` | profile-specific | Graceful-shutdown wait period. |

The `dev` and `prod` profiles provide different executor defaults in `application-dev.yml` and
`application-prod.yml`.

## Operational limitations

- `202 Accepted` confirms local acceptance only, not successful email delivery.
- The executor queue is held in memory. Queued requests are lost if the process terminates before
  they are delivered.
- Retry backoff waits on an executor worker thread. This retains bounded backpressure but reduces
  delivery throughput during prolonged downstream failures.
- The failure handler is not a durable dead-letter store. Exhausted deliveries cannot currently be
  replayed and failure information is lost when the process restarts.
- Rate-limit state is local to one application instance and resets on restart. Multiple replicas do
  not share limits; cluster-wide enforcement requires a gateway or distributed store.
- HTTP Basic authentication depends on HTTPS being enforced by the surrounding infrastructure.
- The application targets Java 25 and requires a Java 25 JDK for its normal Maven build.

For stronger delivery guarantees, replace the local queue and logging failure handler with durable
storage or a message broker. For distributed rate limiting, enforce the policy at the API gateway or
back it with shared state.
