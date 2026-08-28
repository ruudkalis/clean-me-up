# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Hard constraint

**Never modify `clean-me-up-support`.** It is a deliberately ugly "legacy library"
(`SmtpEmail` is a bag of mutable public fields, `SmtpHandler.post` prints to stdout) and the
exercise requires it to stay byte-for-byte unchanged. Adapt to it from `clean-me-up-rest`
instead — that is why `SmtpEmailBuilder` exists.

## Commands

Maven multi-module build; `clean-me-up-rest` is the application, `clean-me-up-support` the legacy jar.

```bash
mvn clean verify                                        # full build + all tests
mvn test                                                # tests only
mvn test -pl clean-me-up-rest -Dtest=EmailControllerTest              # one test class
mvn test -pl clean-me-up-rest -Dtest=EmailControllerTest#rejectsMissingSubject   # one test method
mvn -pl clean-me-up-rest spring-boot:run                # run locally on :8080
docker compose up --build                               # containerised (cp .env.example .env first)
```

No linter or formatter is configured; match the surrounding style (4 spaces, 120 columns).

Java 8 is the target (`java.version` 1.8) — no records, `var`, `List.of`, or text blocks.
Spring Boot 2.2.5, so `javax.*` imports, not `jakarta.*`.

## Architecture

### Request flow

```
POST /api/v1/emails
  EmailController          HTTP ⇄ domain only; @Valid on the DTO does all input checking
  DefaultEmailService      orchestrator, no transaction of its own
    EmailSubmissionService @Transactional — stores EmailMessage (PENDING) and COMMITS
    EmailDeliveryService   @Transactional — one attempt, updates the row
      SmtpEmailSender      @Service adapter → SmtpEmailBuilder → legacy SmtpHandler
EmailRetryScheduler        @Scheduled sweep → EmailDeliveryService for each due row
```

### Invariants that are easy to break

**The outbox split is intentional.** Submission and delivery are separate transactions so the
row (and its message id) is committed *before* the first send. That is what lets a retry repeat
only the sending, from the stored payload. Do not collapse them into one `@Transactional`
method, and do not make `DefaultEmailService` transactional.

**A transport failure is not an HTTP error.** A failed first attempt still returns `202` with
`status: PENDING`; the email is retried in the background. Only failures escaping that
mechanism become `502`. `GET /api/v1/emails/{messageId}` is how clients follow up.

**`SmtpEmailSender` must stay a separate `@Service` bean.** `ServiceExceptionTranslationAspect`
advises `@Service` beans, so the legacy library's untyped exceptions only become
`EmailDeliveryException` when the call crosses that bean boundary. Calling `SmtpHandler`
directly from `EmailDeliveryService` would silently break the `catch (EmailDeliveryException)`
that drives retry bookkeeping.

**The idempotency race is handled across two transactions, deliberately.**
`EmailSubmissionService.submit` does a lookup then an insert; concurrent requests
with the same key both pass the lookup, and the loser fails the unique constraint.
That transaction is doomed the moment the flush fails, so the winner *cannot* be
re-read inside it — `DefaultEmailService.store` catches
`DataIntegrityViolationException` and calls `findByIdempotencyKey`, which starts a
fresh transaction. For that catch to see the real exception type,
`ServiceExceptionTranslationAspect` deliberately lets `DataAccessException`
through unwrapped; do not fold it back into the generic wrap-everything branch.

**Advice ordering is load-bearing.** `GlobalExceptionHandler` has `@ExceptionHandler(Exception.class)`
and would swallow every specific mapping, so it is `@Order(LOWEST_PRECEDENCE)` while
`EmailExceptionHandler` is `HIGHEST_PRECEDENCE`. It also extends `ResponseEntityExceptionHandler`
so Spring MVC's own exceptions keep their real status (405/415/404) instead of becoming 500.

**Package layering:** `common` must never import from `email`. Feature-specific error mapping
belongs in `email/api/EmailExceptionHandler`, sharing the body format via `ApiErrorFactory`.
The domain (`email/domain`) knows nothing about JSON, JPA or the legacy library, and the legacy
`SmtpEmail` is only ever constructed inside `SmtpEmailBuilder`.

**Aspects apply automatically.** The pointcut matches any `@Service` in
`com.effcode.clean.me.rest..*`, so a new service bean gets exception translation and timing
for free — and inherits the rule that `ApplicationException` subclasses pass through unwrapped.

### Idempotency and manual retry

`Idempotency-Key` (header, optional) is stored on `email_message` under a unique
constraint, together with a SHA-256 `request_fingerprint` of the payload. A repeat
with the same key returns the original receipt and `200` instead of `202`; the same
key with a different payload is a `409`. `saveAndFlush` (not `save`) is what makes
the constraint fire inside the service call rather than at commit.

`POST /{messageId}/retry` reopens a message via `EmailMessage.reopen`, which keeps
the attempt counter — so a message that already exhausted its budget gets exactly
one more attempt and settles back to `FAILED` if that fails too.

### Configuration

`SmtpProperties` (`email.smtp.*`) and `RetryProperties` (`email.retry.*`) are validated
`@ConfigurationProperties`; every value is environment-overridable in `application.yml`.
`RetryProperties.backoffAfter(attempts)` holds the exponential-backoff maths.

## Tests

`src/test/resources/application-test.yml` + `@ActiveProfiles("test")` on every Spring test.
**Do not add `src/test/resources/application.yml`** — Spring loads only the first
`classpath:/application.yml` it finds, so a test copy would shadow the main configuration
entirely instead of merging with it.

The test profile sets the retry sweep interval to an hour and the backoff to zero; integration
tests call `retryScheduler.retryDueMessages()` directly so nothing depends on wall-clock timing.
`EmailApiIntegrationTest` mocks only `SmtpHandler` (`@MockBean`) and drives everything else over
real HTTP and a real H2 database.
