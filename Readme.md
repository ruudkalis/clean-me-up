## Clean-me-up

### General instructions
* ☢️ Do NOT commit to the main branch ☢️
* Do not write personal identifiable information, such as your name, in the solution
* Create a new working branch for your solution

### Preconditions
* The application exposes a public REST end-point for sending emails
* The application acts like a facade towards a legacy email library located in module **clean-me-up-support**
* The current implementation is rather ugly
* The API contract has not yet been published so you don't need to be backwards compatible
* Application is located in module **clean-me-up-rest**
* Don't change the legacy module **clean-me-up-support**

### Assignment
* Refactor the code in module **clean-me-up-rest** as you wish
* When you are done you should be rather happy with the code when it comes to: maintenance, quality, structure, architecture, testing, validation etc
* If you left things behind - please note that down in a read-me file
* Create a pull request towards master when you are satisfied with your solution

Estimated time ~4 hours, but feel free to impress us. 

### Stretch goals
When implementing a service - there are lots of things to consider. Some of those are:
* DevOps
* Security
* Documentation
* Versioning
* Monitoring
* Logging
* CI / CD
* Configuration
* Data integrity
* Fault handling

# Refactoring Clean-me-up application
## 🔒 Security & Configuration

This application runs on **Java 17** and **Spring Boot 4.1.0**. It uses stateless Basic Authentication combined with cookie-based CSRF protection.

### Required Configuration Properties
Do not hardcode sensitive secrets. Inject them via environment variables at runtime:

| Property Key | Description | Local Default | Production Environment Variable |
| :--- | :--- | :--- | :--- |
| `app.security.admin.username` | API Basic Auth User | `api_admin` | `API_ADMIN_USER` |
| `app.security.admin.password` | API Basic Auth Pass | `SecurePass123!` | `API_ADMIN_PASSWORD` |
| `app.security.cors.allowed-origins` | Trusted Web Clients | `http://localhost:3000` | `CORS_ORIGINS` |
| `smtpEmail.username` | SMTP Authentication User | `foo` | `SMTP_USER` |
| `smtpEmail.password` | SMTP Authentication Pass | `secret` | `SMTP_PASSWORD` |

### Postman / Client Handshake Testing Flow
Because stateless CSRF protection is enabled, you cannot execute raw data-changing requests directly:
1. Fire a `GET` request to `/api/v1/csrf` matching your basic auth credentials to harvest the safe `XSRF-TOKEN` cookie.
2. Fire your `POST` request to `/api/v1/email/send`, ensuring you pass the token back inside the `X-XSRF-TOKEN` header row.
3. Use the public `OPTIONS` method on endpoints to inspect dynamic structural limits or API scopes without credentials.

## 🚀 Future Roadmap & Enhancements

To scale this microservice from a production-grade skeleton into an enterprise email distribution platform, the following features are planned for future development iterations:

*   **📧 Rich-Text Email Templating (Thymeleaf Integration)**
    *   Transition from sending plain-text message strings to processing dynamic HTML templates.
    *   Allows the use of localized CSS styles, embedded images, and customized branding blocks using the native `spring-boot-starter-thymeleaf` layout engine.

*   **📎 Multipart Attachment Infrastructure**
    *   Extend the `EmailRequest` record schema payload to process and validate multipart files securely.
    *   Enables endpoint clients to transmit invoices, receipts, images, or PDF documentation dynamically through the underlying `JavaMailSender` engine.

*   **🔑 Distributed Identity Scale (Migration to JWT / OAuth2)**
    *   Replace standard stateless HTTP Basic Auth credentials with encrypted, short-lived **JSON Web Tokens (JWT)**.
    *   Crucial for architectural scaling when decoupling this email engine into an isolated microservices network via centralized API Gateways.
