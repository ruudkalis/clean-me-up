# Clean Me Up REST

Spring Boot facade around the legacy email implementation in `clean-me-up-support`.
The legacy module is treated as an external dependency and is not modified.

## API

Send an email using:

```http
POST /v1/emails
Content-Type: application/json
Idempotency-Key: <client-generated-uuid>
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
curl -H "Content-Type: application/json" \
  -H "Idempotency-Key: $(uuidgen | tr '[:upper:]' '[:lower:]')" \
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
| `202 Accepted` | The request is waiting in the local email queue; the response includes its ID. |
| `400 Bad Request` | The JSON is malformed or required email fields are invalid. |
| `429 Too Many Requests` | The local email queue is full. |

Check a request with `GET /v1/emails/{id}`. It returns `QUEUED`, `PROCESSING`, `DELIVERED`, or
`FAILED`; unknown or expired IDs return `404`.

## Service behavior

Clean Me Up accepts email requests asynchronously, deduplicates retries by `Idempotency-Key`, and
exposes delivery state by ID. Work is queued in memory and passed to the legacy SMTP adapter, so
queue and status data are local rather than durable or shared across instances.

For implementation details, configuration, and operational boundaries, see the
[service functionality guide](SERVICE_FUNCTIONALITY.md).

## API documentation

Swagger UI is available at [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).
The OpenAPI specification is available as JSON at `/v3/api-docs` and YAML at `/v3/api-docs.yaml`.
The Swagger UI includes the Emails API and a separate Actuator group for the exposed `health` and
`info` endpoints.

## Security

The API is currently public. `JwtValidationFilter` is a pass-through placeholder for a future JWT
integration; it does not authenticate or validate requests.

Add real authentication at the edge or implement this filter only when the token issuer, claims,
and authorization rules are known.

## Delivery

The request is placed on a single-worker, in-memory queue with room for 100 waiting requests. This
provides basic backpressure without retry or persistence. Delivery failures are logged; queued work
is lost if the process stops.

The server generates an email ID for every accepted request and returns it in the response. The
same ID is included in queue, duplicate, delivery, failure, and backpressure logs, so it is the
single value used to trace an email. Clients must provide a unique `Idempotency-Key` UUID (up to
128 characters) for each logical email operation. Repeating a key returns its original email ID
and does not queue another delivery; reusing it for a different payload still returns the original
ID. Idempotency and delivery records expire after 24 hours; the oldest records are evicted once the
local store reaches 10,000 entries. This is not a durable or multi-instance guarantee.

## Configuration

Required environment variables:

| Variable | Description |
|---|---|
| `SMTP_USERNAME` | Username passed to the legacy SMTP payload. |
| `SMTP_PASSWORD` | Password passed to the legacy SMTP payload. |

Optional environment variables:

| Variable | Default | Description |
|---|---:|---|
| `EMAIL_EXECUTOR_WORKERS` | `1` | Concurrent email deliveries. Use `2` as the initial maximum on a micro instance. |
| `EMAIL_QUEUE_CAPACITY` | `100` | Waiting email requests before the API returns `429`. |
| `EMAIL_SHUTDOWN_AWAIT_SECONDS` | `30` | Maximum graceful-shutdown wait for queued work. |
| `EMAIL_STATUS_TTL_HOURS` | `24` | Lifetime of local status and idempotency records. |
| `EMAIL_STATUS_MAX_RECORDS` | `10000` | Maximum local status and idempotency records. |
| `EMAIL_STATUS_CLEANUP_CRON` | `0 0 0 * * *` | Daily cleanup schedule for expired local records. |

Actuator exposes `health` and `info` under `/actuator`.

## Container and deployment

Build the Java 17 container image from the repository root:

```bash
mvn -pl clean-me-up-rest -am package -DskipTests
docker build -t clean-me-up-rest:local .
```

The Dockerfile is runtime-only: Jenkins creates the JAR and runs `mvn verify` before the image
build. The Maven command above is only needed when building an image locally.

Run it by providing the SMTP credentials at runtime:

```bash
docker run --rm --memory=1g -p 8080:8080 \
  -e SMTP_USERNAME=example-user \
  -e SMTP_PASSWORD=example-password \
  clean-me-up-rest:local
```

The image exposes a Docker health check for `/actuator/health` and limits the JVM heap to 50% of
the container memory. For a single-instance deployment, set the SMTP variables and run:

```bash
docker compose up --build
```

Structured application logs are written to `stderr`. The container discards `stdout` so the
legacy adapter's `System.out` output, which can include email content or credentials, is not
emitted by the container. This is a deployment safeguard; the legacy module remains unchanged.

## CI/CD

The root `Jenkinsfile` runs `mvn verify` in a Java 17 Maven container, publishes test results,
builds the application image, then performs a local mock deployment. A test failure stops the
pipeline before either later stage can run. Jenkins requires a Docker-capable agent labelled
`docker` and the Docker Pipeline plugin.

## Operational limitations

- The application and supplied Docker image require Java 17 or newer.
