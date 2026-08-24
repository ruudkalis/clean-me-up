# Clean-me-up

## Overview

This module refactors the email-sending REST service in `clean-me-up-rest`. The
original implementation exposed a single controller that took raw request
parameters, performed ad-hoc validation, hardcoded SMTP credentials, and called
the legacy support library directly. The refactoring separates concerns into
three layers, moves validation to the edge and invariants into the domain,
isolates the legacy library behind a port, and centralises error handling.

The legacy module `clean-me-up-support` is treated as read-only and is not
modified.

## Architecture

The `email` package is split into three layers:

- **api** — `EmailController`, `EmailRequest`, `ApiExceptionHandler`. HTTP
  concerns only: accepts a JSON request, validates it, translates domain
  outcomes to HTTP responses.
- **domain** — `Email`, `EmailService`, `EmailSender` (interface),
  `EmailDeliveryException`. The core model and behaviour, with no knowledge of
  HTTP or of the legacy SMTP library.
- **infrastructure** — `SmtpEmailSender`, `SmtpProperties`. The adapter that
  implements the domain `EmailSender` port on top of the legacy `SmtpHandler`.

Dependencies point inward. The api layer depends on the domain; the
infrastructure layer depends on the domain (it implements a domain interface).
The domain depends on nothing outward — it does not import Spring web types or
the legacy support library. This keeps the domain testable in isolation and
means the legacy library can be replaced by editing only the infrastructure
layer.

## Key decisions and trade-offs

- **POST + JSON body + versioned path.** Sending an email is a non-idempotent
  action with structured input, so it is a `POST` with a JSON body to
  `/api/v1/email` rather than query parameters. The path is versioned so the
  contract can evolve without breaking existing clients.
- **202 Accepted as the honest status.** The service hands the message to an
  SMTP backend; successful acceptance for delivery is not proof of final
  delivery. `202 Accepted` states that honestly rather than implying completion
  with `200 OK`.
- **Constructor injection, immutable types.** Collaborators are injected via
  constructors (no field injection), and `EmailRequest` and `Email` are
  immutable. This makes dependencies explicit, supports plain unit testing
  without a Spring context, and removes shared mutable state.
- **Port/adapter isolating the legacy library.** The domain defines the
  `EmailSender` port and depends only on that abstraction. `SmtpEmailSender` is
  the single class that references `SmtpHandler`/`SmtpEmail`, confining the
  legacy surface to one place.
- **Validation at the edge, invariants in the domain.** `EmailRequest` is
  validated with `javax.validation` at the controller boundary, giving clients
  clear `400` responses. The `Email` domain type independently enforces its own
  invariants in its constructor, so a valid `Email` cannot be constructed from
  bad data regardless of entry point.
- **Centralised error handling.** A single `@RestControllerAdvice`
  (`ApiExceptionHandler`) maps exceptions to HTTP status codes and returns a
  simple, consistent error body without stack traces or internal class names.
  RFC 7807 (`application/problem+json`) was considered and deliberately not
  implemented to keep the response shape small; it remains a straightforward
  future change.
- **Credentials externalised.** SMTP username and password are bound from
  configuration (`SmtpProperties`) sourced from environment variables, not
  hardcoded in source and not committed to the repository.

## Known issues / left behind

### SECURITY: legacy code prints the password to stdout

`SmtpEmail.toString()` includes the `password` field, and `SmtpHandler.post()`
prints the full object to stdout. Any email send therefore logs the SMTP
password in clear text. The root cause is in the read-only `clean-me-up-support`
module and cannot be fixed from `clean-me-up-rest`.

Recommended fix: rewrite the legacy module so that `toString()` never includes
credentials and `post()` does not log the full object. An adapter-side
`toString()` override was considered as a mitigation but rejected as brittle
symptom-masking that leaves the underlying leak in place.

### Spring Boot 2.2.5 is end-of-life

The project targets Spring Boot 2.2.5, which is out of support and carries known
CVEs. Upgrading to a supported release is recommended.

## Stretch goals not yet done (future work)

- CI/CD pipeline and automated build/test on push.
- OpenAPI/Swagger documentation of the endpoint and error contract.
- RFC 7807 problem-details error responses.
- Observability: metrics and structured logging around send attempts and
  failures.
- Asynchronous delivery with retry and a dead-letter path for failed sends.
- Integration test exercising the real wiring end to end, in addition to the
  current unit and web-slice tests.

## Use of AI

I used AI tools (Claude, via chat and Claude Code) to speed up the work, in the
following ways:

- **As a reviewer and sounding board.** I worked through the code smells,
  target architecture, and trade-offs in dialogue with an AI assistant, using it
  to pressure-test my reasoning and surface things I might have missed. The
  design decisions — layering, the port/adapter boundary, error-handling
  strategy, how to handle the credential leak — are my own; the assistant
  challenged and refined them rather than made them.
- **For code generation.** Once I had decided on a design, I used Claude Code to
  generate boilerplate and a first draft of the tests, which I then reviewed,
  trimmed, and adjusted. I removed generated tests I would not have written
  myself and kept the set deliberately small.
- **For drafting this README**, which I then edited for accuracy against the
  actual code.

I reviewed and understand all code in this submission and can explain any part
of it.