# Social Assistance Fund — Senior Java Developer Practical Assessment

Backend implementation for the Social Assistance application vertical slice described in the supplied assessment brief.

## 1. Assessment constraints

- Maximum candidate effort: **8 hours**. This is active effort, not elapsed calendar time.
- Record only the candidate's actual working time in the effort log below.
- Stop implementation when the candidate reaches eight hours; submit the working state and document incomplete scope.
- Correctness, data integrity, security, tests and design reasoning take priority over feature volume.
- The candidate must personally review and be able to explain every submitted design and code decision.

## 2. Required stack

- Java 21 (the brief permits Java 17 or later)
- Spring Boot 3.5.7, Spring Web, Spring Data JPA / Hibernate
- MySQL 8.4 and Flyway
- Spring Security with BCrypt password hashing
- JUnit 5, Mockito and Testcontainers for MySQL
- OpenAPI / Swagger UI and Spring Boot Actuator
- Vue.js with Pebble templates is a required frontend deliverable; it is not yet implemented in this backend-first phase.

## 3. Run locally

Prerequisites: JDK 21, Maven 3.9+, MySQL 8.4+. Create a database or allow the configured local URL to create it.

Start the local database with `docker compose up -d mysql`. The compose credentials are disposable local-only values. Set environment variables before running; do not use the local demo credentials outside a disposable local environment:

```bash
export DB_URL='jdbc:mysql://localhost:3306/social_assistance_fund?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USERNAME='social_app'
export DB_PASSWORD='local_app_password'
export DATA_ENTRY_USERNAME='entry.officer'
export DATA_ENTRY_PASSWORD='replace-with-a-strong-local-password'
export APPROVER_USERNAME='approver'
export APPROVER_PASSWORD='replace-with-another-strong-local-password'
export CORS_ALLOWED_ORIGINS='http://localhost:5173'

mvn clean verify
mvn spring-boot:run
```

The local defaults `entry.officer / ChangeMe123!` and `approver / ChangeMe123!` are convenience-only demo credentials. Passwords are BCrypt-hashed when the in-memory local users are created. Override both passwords before any shared demonstration. No production identity provider is integrated.

- The API is intentionally unversioned under `/api` for this time-boxed exercise; introduce `/api/v1` before publishing a stable external contract.

Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`
- Metrics: `http://localhost:8080/actuator/metrics`

Flyway applies `V1` through `V6` on startup. V5 inserts a clearly labelled demo geography hierarchy; replace it with authoritative county data for a real deployment.

## 4. Authentication and roles

HTTP Basic is used as the assessment's documented local demonstration method. Users are held in an in-memory `UserDetailsService`, with passwords encoded using BCrypt. The roles are:

- `DATA_ENTRY_OFFICER`: create, read, edit own DRAFT / RETURNED_FOR_CORRECTION records, and submit / resubmit them.
- `APPROVER`: read records, start review, complete official-use details, approve, reject or return for correction.

Unauthenticated protected requests are handled by Spring Security (401); authenticated users without the required role receive 403. Replace local in-memory users with the client's identity provider and persistent account lifecycle before production.

## 5. Backend API

All application APIs require authentication.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/applications` | Create an incomplete or complete DRAFT |
| PUT | `/api/applications/{id}` | Replace editable draft data; requires `If-Match: <version>` |
| GET | `/api/applications/{id}` | Read application details (including applicant data) |
| GET | `/api/applications` | Search and paginate; default size 2, maximum 100 |
| POST | `/api/applications/{id}/workflow/submit` | Submit / resubmit; requires `Idempotency-Key` |
| POST | `/api/applications/{id}/workflow/start-review` | Approver starts review |
| POST | `/api/applications/{id}/official-use` | Approver records official-use section during review |
| POST | `/api/applications/{id}/workflow/approve` | Approve; requires `Idempotency-Key` |
| POST | `/api/applications/{id}/workflow/reject` | Reject; JSON body must contain a reason |
| POST | `/api/applications/{id}/workflow/return` | Return for correction; JSON body must contain a reason |

Lookup endpoints for the cascading geography controls and configurable values:

- `GET /api/lookups/counties`
- `GET /api/lookups/sub-counties?countyId=1`
- `GET /api/lookups/locations?subCountyId=1`
- `GET /api/lookups/sub-locations?locationId=1`
- `GET /api/lookups/villages?subLocationId=1`
- `GET /api/lookups/programmes`, `/sexes`, `/marital-statuses`

Application list filters: `name`, `status`, `from`, `to`, `programmeId`, `countyId`, `subCountyId`, `locationId`, `subLocationId`, `villageId`, plus Spring pageable `page`, `size`, and `sort` parameters.

### Example create draft

```http
POST /api/applications
Authorization: Basic <data-entry-officer-credentials>
Content-Type: application/json

{
  "firstName": "Amina",
  "lastName": "Example",
  "idNumber": "A1234567",
  "applicationDate": "2026-12-05",
  "applicantSignedDate": "2026-12-05",
  "telephoneContacts": ["+254700000001"],
  "villageId": 1,
  "programmeIds": [1]
}
```

Drafts may be incomplete. Submission enforces first name, last name, valid unique alphanumeric ID/passport number (maximum 20 characters), application date, applicant signed date not earlier than application date, date of birth, postal and physical addresses, at least one telephone contact, sex, marital status, village and at least one active programme.

### Example workflow actions

```http
POST /api/applications/1/workflow/submit
Idempotency-Key: submit-application-1-attempt-1

POST /api/applications/1/workflow/reject
Content-Type: application/json

{"reason":"Eligibility evidence is incomplete"}
```

The approval/rejection notification is recorded in `notification_outbox` and dispatched through a provider interface. The included provider is a local stub that logs only the event key/channel/recipient-presence, never the recipient or message payload. Failed deliveries are retried up to five attempts; a production provider must enforce idempotency using the outbox event key.

## 6. Workflow and data integrity

`DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED | REJECTED | RETURNED_FOR_CORRECTION -> SUBMITTED`

- Workflow rules are enforced in the service layer, not only in the UI.
- Only the creator may edit their DRAFT or RETURNED_FOR_CORRECTION application.
- Only an APPROVER may start review, approve, reject or return an application.
- Official-use details are recorded during UNDER_REVIEW; approval requires all official-use fields.
- Rejection and return actions require a reason.
- SUBMITTED / UNDER_REVIEW records cannot be edited by the data-entry officer; APPROVED / REJECTED records cannot be edited through the normal update endpoint.
- Invalid transitions return HTTP 409 using a consistent Problem Details response.
- `@Version` plus the required `If-Match` request header protects against stale edits. A database optimistic-lock race is also translated to HTTP 409.
- Submission and approval require an idempotency key. The unique key record, state change, audit event and notification outbox entry are written in one database transaction. A repeated key for the same application/action returns the current application without writing a second transition. Reusing a key for another operation returns 409.
- The notification outbox is committed with the decision; an external notification failure cannot roll back the already committed decision because delivery is performed by a separate scheduled dispatcher.

## 7. Database and privacy notes

- Flyway versioned migrations create lookup tables, the County > Sub-county > Location > Sub-location > Village hierarchy, applications, programme links, normalized telephone contacts, audit events, notification outbox and idempotency keys.
- IDs are integer primary / foreign keys except append-only audit, outbox and idempotency sequence IDs.
- Applicant telephone contacts are stored as child rows, not a comma-separated field.
- The ID/passport number is returned only from authenticated application endpoints; avoid writing it to logs. Operational logs include a request/correlation ID and must not contain credentials, tokens or complete identifiers.
- Audit events are append-only: MySQL triggers reject UPDATE and DELETE, and an integration test verifies this behaviour.
- No external email/SMS service is called from the approval transaction.
- A Java/JPA search implementation is used instead of a stored procedure/view because the assessment's filters are dynamic and the same query rules are easier to test and evolve in the service/repository layer. Revisit after query-plan measurement with representative data.

## 8. Candidate effort log — fill in actual time only

| Session | Date | Start | End | Active effort | Work completed |
|---|---|---|---|---:|---|
| 1 | | | | | |
| 2 | | | | | |
| **Total** | | | | **TBD** | Enter actual candidate effort before submission |

Do not count elapsed waiting time as active effort. Stop implementation when the candidate's recorded active effort reaches eight hours.

## 9. Current implementation status

Implemented in this backend phase:

- Core applicant/application domain and normalized telephone contacts.
- County hierarchy and demo seed hierarchy.
- Configurable programme, sex, marital-status and workflow-status lookup data.
- Application create, update, detail retrieval, server-side pagination and requested search filters.
- Workflow transitions and service-layer rules.
- Role-based local authentication, BCrypt password encoding and explicit CORS configuration.
- JPA optimistic locking, version precondition and idempotency keys for submit/approve.
- Transactional audit records and notification outbox requests.
- Problem Details error handling, correlation ID propagation and two Micrometer counters.
- OpenAPI / Swagger and Actuator configuration.
- Unit tests for selected workflow authorization/validation cases and a Testcontainers MySQL migration test.

Not yet completed / not yet verified:

- Vue.js interface rendered with Pebble templates.
- Full controller/API tests for all required cases, MySQL repository behaviour, true two-client stale-write concurrency, transaction rollback/atomicity and notification retry behaviour.
- Real external email/SMS provider integration, multi-instance outbox claiming/locking and delivery backoff.
- Authoritative Kenyan geography seed dataset.
- Full end-to-end build and test run. Maven and Docker are not installed in the current build environment, and external dependency downloads are unavailable; therefore **no successful build or test result is claimed**.

Before submission, run `mvn clean verify` in an environment with Maven, Docker and MySQL Testcontainers support; fix all failures; update this section with actual results; and ensure the candidate personally understands and can explain the implementation.

## Web frontend

The assessment UI is integrated into the Spring Boot application using a Pebble page and Vue 3 (loaded from the Vue CDN). No separate frontend build or deployment is required.

- Open `http://localhost:8080/` (or `/app`) after starting the backend.
- Sign in with the demo accounts configured in `SecurityConfig`:
  - Data Entry Officer: `entry.officer` / `ChangeMe123!`
  - Approver: `approver` / `ChangeMe123!`
- The frontend calls the existing `/api/applications` and `/api/lookups` endpoints using HTTP Basic authentication.
- The page includes application search/list/detail, draft creation and editing, cascading geography selectors, multi-programme selection, submission, review, official-use details, approval, rejection, and return-for-correction actions.
- For non-default usernames/passwords, configure the corresponding `app.security.*` properties in `application.yml` or environment variables. The UI determines the role from `/api/session`, not from the username.

The page loads Vue 3 and Google Fonts from public CDNs, so those assets require internet access in the browser. The application itself serves the page and local CSS/JavaScript from Spring Boot.
