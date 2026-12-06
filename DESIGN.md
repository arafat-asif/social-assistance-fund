# Social Assistance Fund — Design Note

## Component / deployment view

```mermaid
flowchart LR
  Browser[Vue.js + Pebble UI - pending] --> API[Spring Boot REST API]
  API --> Security[Spring Security roles]
  API --> Service[Application service / workflow]
  Service --> JPA[Spring Data JPA / Hibernate]
  JPA --> DB[(MySQL 8.4)]
  Service --> Audit[Audit events]
  Service --> Outbox[Notification outbox]
  Outbox --> Dispatcher[Scheduled outbox dispatcher] --> Provider[Email / SMS provider stub]
  API --> Obs[Actuator / Micrometer / correlation IDs]
```

## Principal entities and relationships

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

Lookup tables hold sex, marital status, programme and application status values. Programme links and telephone contacts are separate child tables to keep repeating values normalized.

## Transaction boundaries and workflow

Each create/update/workflow operation is one Spring transaction. The service layer validates the current state and actor before mutating the aggregate. The application row, audit event, idempotency key and (for approve/reject) notification outbox request commit atomically. The scheduled dispatcher delivers outbox records after commit through a provider interface. The local stub logs no recipient or payload. Invalid transitions produce HTTP 409.

## Authentication and authorization

Local HTTP Basic users are supplied by an in-memory `UserDetailsService`; passwords are BCrypt encoded. `DATA_ENTRY_OFFICER` creates and edits only their own drafts/returned applications and submits them. `APPROVER` starts review and records official-use/decision actions. This is the brief's local demonstration method, not a production identity integration.

## Optimistic locking and idempotency

The application entity has JPA `@Version`. Update requests must send the version returned by the API in `If-Match`; the service rejects stale versions, and database optimistic-lock races are translated to 409. Submit and approve require a unique `Idempotency-Key` stored in the same transaction as the transition/audit/outbox write. The outbox has a unique event key per application decision.

## Audit and notification failure handling

Creation, material modification, official-use completion and each workflow transition write an audit event with actor and timestamp. Approval/rejection enqueue a notification request in the same transaction. Delivery is asynchronous in the intended design so provider failure cannot roll back a committed decision. The dispatcher retries failed messages up to five attempts and passes the event key as the provider idempotency key. Production should add multi-instance row claiming/locking, exponential backoff and delivery receipts.

## Scaling, privacy and operational assumptions

MySQL is the system of record. Search has indexes for name and status/date and uses bounded server-side pagination (default 2, maximum 100). Further indexing must follow query plans on representative data. Actuator exposes health/metrics; correlation IDs are propagated in `X-Request-ID` and MDC. Credentials are environment-supplied; complete identifiers, passwords and tokens must not be logged. The local demo geography must be replaced with the Secretariat's authoritative dataset.

## Trade-offs, limitations and next hardening steps

1. Local in-memory users are used because the brief permits seeded local test users; production should integrate the client's identity provider and account lifecycle.
2. The local dispatcher and provider stub are present; production still needs multi-instance row claiming, exponential backoff, dead-letter handling and provider delivery receipts.
3. Dynamic search uses JPA Specifications rather than a stored procedure/view; validate query plans and add composite indexes based on real data.

Next: (a) finish Vue/Pebble UI; (b) complete controller, MySQL, concurrency, rollback and idempotency integration tests; (c) complete production-grade notification delivery/monitoring and authoritative geography seeding.
