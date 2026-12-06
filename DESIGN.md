# Social Assistance Fund — Design Note

## 1. Component and Deployment View

The application uses a layered Spring Boot backend with an integrated Vue.js frontend rendered through Pebble templates.

```mermaid
flowchart LR
    Browser["Browser"]
    UI["Vue.js 3 + Pebble UI"]
    API["Spring Boot Web / REST API"]
    Security["Spring Security"]
    Service["Application Service / Workflow"]
    JPA["Spring Data JPA / Hibernate"]
    DB[("MySQL 8.4")]
    Audit["Audit Events"]
    Outbox["Notification Outbox"]
    Dispatcher["Scheduled Outbox Dispatcher"]
    Provider["Email / SMS Provider Stub"]
    Obs["Actuator / Micrometer / Correlation IDs"]

    Browser --> UI
    UI --> API
    API --> Security
    Security --> Service
    Service --> JPA
    JPA --> DB
    Service --> Audit
    Service --> Outbox
    Outbox --> Dispatcher
    Dispatcher --> Provider
    API --> Obs
```

The frontend is served by the Spring Boot application. It communicates with the backend through authenticated REST endpoints. No separate frontend deployment is required.

## 2. Principal Entities and Relationships

```mermaid
erDiagram
    COUNTY ||--o{ SUB_COUNTY : contains
    SUB_COUNTY ||--o{ LOCATION : contains
    LOCATION ||--o{ SUB_LOCATION : contains
    SUB_LOCATION ||--o{ VILLAGE : contains
    VILLAGE ||--o{ SOCIAL_APPLICATION : locates
    SOCIAL_APPLICATION ||--o{ APPLICATION_TELEPHONE_CONTACTS : has
    SOCIAL_APPLICATION ||--o{ APPLICATION_PROGRAMMES : selects
    PROGRAMME ||--o{ APPLICATION_PROGRAMMES : selected_by
    SOCIAL_APPLICATION ||--o{ APPLICATION_AUDIT_EVENTS : audited_by
    SOCIAL_APPLICATION ||--o{ NOTIFICATION_OUTBOX : queues
```

Lookup tables hold sex, marital status, programme and application status values.

Programme associations and telephone contacts are maintained as separate child tables to normalize repeating values and avoid comma-separated data.

The application also uses idempotency records to prevent duplicate workflow operations.

## 3. Transaction Boundaries and Workflow

Application creation, updates and workflow operations are handled through Spring-managed transactions.

The service layer validates the current application state, authenticated actor and requested operation before changing the application.

Where applicable, application state changes, audit events, idempotency records and notification outbox entries are persisted within the same database transaction.

The workflow is:

`DRAFT → SUBMITTED → UNDER_REVIEW → APPROVED / REJECTED / RETURNED_FOR_CORRECTION`

Returned applications can be corrected and resubmitted.

The main workflow rules are enforced in the service layer rather than relying on frontend controls.

Invalid state transitions produce HTTP 409 Conflict.

Notification delivery is performed separately from the approval or rejection transaction. A notification provider failure therefore does not roll back an already committed application decision.

## 4. Authentication and Authorization

The assessment implementation uses Spring Security with HTTP Basic authentication.

Local users are supplied through an in-memory `UserDetailsService`, and passwords are encoded using BCrypt.

Two roles are supported:

**DATA_ENTRY_OFFICER**
- Creates applications.
- Edits only their own DRAFT and RETURNED_FOR_CORRECTION applications.
- Submits and resubmits applications.

**APPROVER**
- Views applications.
- Starts application reviews.
- Records official-use information.
- Approves, rejects or returns applications for correction.

Authorization is enforced on the backend.

The in-memory user configuration is intended for local assessment demonstration, not production identity management. A production deployment should integrate with the client's identity provider and account lifecycle.

## 5. Optimistic Locking and Idempotency

The application entity uses JPA `@Version` for optimistic locking.

Update requests must provide the version returned by the API through the `If-Match` request header.

Stale updates are rejected with HTTP 409 Conflict. Database-level optimistic-locking conflicts are also translated into conflict responses.

Submission and approval operations require an `Idempotency-Key`.

The key is stored transactionally with the corresponding workflow operation and associated records. Repeating the same key for the same application and operation does not create another transition. Reusing a key for a different operation results in a conflict.

This protects the application against duplicate submissions and approval requests caused by retries or repeated client requests.

## 6. Audit and Notification Failure Handling

Application creation, material modifications, official-use updates and workflow transitions generate audit records containing the actor and timestamp.

Audit records are append-only. Database triggers prevent UPDATE and DELETE operations.

Approval and rejection operations enqueue notification requests in the notification outbox within the same transaction as the decision.

A scheduled dispatcher processes pending outbox records through a provider interface.

The included provider is a local demonstration stub. It does not send actual email or SMS messages and avoids logging recipient details or message payloads.

The implementation supports retry attempts for failed notification deliveries, with a maximum of five attempts.

Production hardening should include:
- Multi-instance outbox row claiming and locking.
- Exponential retry backoff.
- Dead-letter handling.
- Provider delivery receipts.
- Provider-side idempotency using the outbox event key.

## 7. Frontend Design

The frontend uses Vue.js 3 with Pebble templates and is integrated into the Spring Boot application.

It provides:

- Login interface.
- Application dashboard and listing.
- Search and pagination.
- Draft creation and editing.
- Multiple telephone contacts.
- Multiple programme selection.
- Cascading geographical selectors.
- Application detail view.
- Submission and resubmission.
- Approver review actions.
- Official-use information.
- Approval, rejection and return-for-correction actions.

The frontend uses the backend session-information endpoint to determine the authenticated user's role and displays actions according to the user's permissions.

The backend remains the authoritative enforcement point for authorization and workflow rules.

Vue.js and Google Fonts are loaded from public CDNs, so the browser requires internet access for those external assets.

## 8. Scaling, Privacy and Operational Assumptions

MySQL is the system of record.

Application search uses server-side filtering and pagination. The default page size is two records, with a maximum of 100.

Further indexing and query optimization should be based on query-plan analysis using representative data volumes.

Spring Boot Actuator exposes application health and metrics. Correlation IDs are propagated through `X-Request-ID` and the logging context.

Credentials are supplied through application configuration or environment variables. Passwords, tokens and complete applicant identifiers must not be written to operational logs.

The demonstration geography dataset must be replaced with the Secretariat's authoritative geographical dataset before production use.

The local application uses HTTP Basic authentication and in-memory users; production deployment requires an appropriate identity-management solution and secure transport configuration.

## 9. Testing and Verification

The project includes JUnit 5 and Mockito tests, together with MySQL integration tests using Testcontainers.

The latest verified command was:

```bash
mvn clean verify
```

The confirmed result was:

```text
Tests run:      8
Failures:       0
Errors:         0
Skipped:        0

BUILD SUCCESS
```

The current tests cover selected workflow, authorization, validation, database migration and audit immutability scenarios.

The passing test result does not imply exhaustive coverage of every endpoint or production failure scenario.

## 10. Trade-offs, Limitations and Next Hardening Steps

1. **Identity management:** In-memory users are used for the assessment's local demonstration. Production should integrate with the client's identity provider and persistent account lifecycle.

2. **Notification delivery:** The scheduled dispatcher and provider stub demonstrate the outbox pattern. Production requires multi-instance row claiming, robust retry policies, dead-letter handling and delivery receipts.

3. **Dynamic search:** JPA-based search is used instead of stored procedures or database views because the assessment requires multiple optional filters. Query plans and additional composite indexes should be evaluated using representative production data.

4. **Geographical data:** The current seed data is for demonstration. It should be replaced with authoritative Kenyan geographical data.

5. **Test coverage:** The current test suite verifies selected application scenarios. Additional controller tests, two-client concurrency tests, transaction rollback tests, idempotency retry tests and notification failure tests remain valuable improvements.

6. **Production readiness:** External identity integration, real email/SMS delivery, operational monitoring, deployment hardening and performance testing remain outside the scope of this assessment implementation.

The implementation prioritizes business-rule enforcement, data integrity, authorization, workflow correctness and a working full-stack vertical slice within the assessment's time constraints.