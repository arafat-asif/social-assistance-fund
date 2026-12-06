# Social Assistance Fund
## Senior Java Developer – Practical Assessment

A full-stack Social Assistance application developed as a focused vertical slice for the Senior Java Developer practical assessment.

The application provides applicant registration, application management, programme selection, geographical hierarchy, role-based workflow processing, audit logging and notification outbox handling.

---

## 1. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend development |
| Spring Boot 3.5.7 | Application framework |
| Spring Web | REST APIs and web controllers |
| Spring Data JPA / Hibernate | Database persistence |
| MySQL 8.4 | Relational database |
| Flyway | Database schema migrations |
| Spring Security | Authentication and authorization |
| BCrypt | Password hashing |
| Vue.js 3 | Frontend application |
| Pebble | Server-side HTML templating |
| JUnit 5 | Automated testing |
| Mockito | Unit testing and mocking |
| Testcontainers | MySQL integration testing |
| OpenAPI / Swagger | API documentation |
| Spring Boot Actuator | Health checks and metrics |
| Maven | Build and dependency management |

---

## 2. Key Features

### Application Management
- Create incomplete or complete application drafts.
- Update editable applications.
- Retrieve application details.
- Search and paginate application records.
- Maintain multiple telephone contacts per applicant.
- Associate applications with multiple programmes.
- Validate mandatory information before submission.

### Geographical Hierarchy

The application supports cascading geographical selection:

**County → Sub-county → Location → Sub-location → Village**

A demonstration geography dataset is included. Authoritative Kenyan geographical data should replace it before production deployment.

### Configurable Lookup Data
- Sex
- Marital status
- Programmes
- Application statuses

### Application Workflow

The supported workflow is:

`DRAFT → SUBMITTED → UNDER_REVIEW → APPROVED / REJECTED / RETURNED_FOR_CORRECTION`

Returned applications can be corrected and resubmitted.

Workflow transitions and authorization rules are enforced in the backend service layer, not only in the frontend.

### Role-Based Access Control

**Data Entry Officer**
- Create applications.
- View authorized application records.
- Edit owned draft and returned applications.
- Submit and resubmit applications.

**Approver**
- View applications.
- Start application reviews.
- Record official-use information.
- Approve applications.
- Reject applications with a reason.
- Return applications for correction with a reason.

---

## 3. Architecture and Engineering Decisions

The application follows a layered architecture:

| Layer | Responsibility |
|---|---|
| Controller | Handles HTTP requests and responses |
| Service | Implements business rules and workflow transitions |
| Repository | Handles database access |
| Domain | Contains entities and application state |
| DTO | Defines request and response structures |
| Configuration | Manages security and application configuration |

### Transaction Management

Spring's `@Transactional` annotation is used to maintain database consistency during application operations and workflow transitions.

Relevant workflow changes, audit records, idempotency records and notification outbox entries are persisted transactionally where applicable.

### Optimistic Locking

JPA `@Version` is used to detect concurrent modifications.

Application updates require an `If-Match` version header. Stale updates are rejected with HTTP 409 Conflict.

### Idempotency

Submission and approval operations require an `Idempotency-Key`.

Repeated requests using the same key for the same operation do not create duplicate workflow transitions. Reusing a key for another operation results in a conflict response.

### Audit Trail

Application changes and workflow actions are recorded in an audit table.

Database triggers prevent updates and deletions of audit records. Integration tests verify this behaviour.

### Notification Outbox

Approval and rejection notification requests are recorded in a transactional outbox.

A separate scheduled dispatcher processes pending notifications through a provider interface. The included provider is a local demonstration stub, not a real email or SMS integration.

### Error Handling

The application uses consistent Problem Details responses for validation failures, authorization failures and invalid workflow transitions.

### API Documentation

OpenAPI documentation and Swagger UI are provided for API exploration and testing.

---

## 4. Project Structure

```text
social-assistance-fund/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── ke/go/socialassistance/
│   │   │       ├── audit/
│   │   │       ├── config/
│   │   │       ├── domain/
│   │   │       ├── dto/
│   │   │       ├── exception/
│   │   │       ├── notification/
│   │   │       ├── repository/
│   │   │       ├── service/
│   │   │       └── web/
│   │   └── resources/
│   │       ├── db/migration/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   └── js/
│   │       ├── templates/
│   │       └── application.yml
│   └── test/
│       └── java/
├── DESIGN.md
├── README.md
├── compose.yaml
└── pom.xml
```

---

## 5. Prerequisites

- JDK 21
- Maven 3.9+
- Docker Desktop
- MySQL 8.4, or Docker to run the supplied database container

Docker Desktop must be running when executing the Testcontainers integration tests.

---

## 6. Database Setup

Start MySQL using Docker Compose:

```bash
docker compose up -d mysql
```

The application uses the following environment variables:

| Variable | Purpose |
|---|---|
| `DB_URL` | Database connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `DATA_ENTRY_USERNAME` | Data Entry Officer username |
| `DATA_ENTRY_PASSWORD` | Data Entry Officer password |
| `APPROVER_USERNAME` | Approver username |
| `APPROVER_PASSWORD` | Approver password |

Example for Windows PowerShell:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/social_assistance_fund?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="social_app"
$env:DB_PASSWORD="local_app_password"

$env:DATA_ENTRY_USERNAME="entry.officer"
$env:DATA_ENTRY_PASSWORD="replace-with-a-strong-password"

$env:APPROVER_USERNAME="approver"
$env:APPROVER_PASSWORD="replace-with-another-strong-password"
```

These are local demonstration settings. Use strong credentials in any shared environment.

Flyway automatically applies migrations V1 through V6 when the application starts.

---

## 7. Running the Application

Run the following command from the project root:

```bash
mvn spring-boot:run
```

Open the frontend:

**http://localhost:8080/**

Alternative route:

**http://localhost:8080/app**

The Vue.js frontend is served directly by Spring Boot. No separate frontend build or deployment is required.

---

## 8. Frontend

The frontend is implemented using Vue.js 3 and Pebble templates.

Implemented functionality includes:

- Login interface.
- Application dashboard and status overview.
- Application listing and search.
- Draft creation and editing.
- Multiple telephone contacts.
- Multiple programme selection.
- Cascading geographical dropdowns.
- Application detail view.
- Submission and resubmission.
- Approver review actions.
- Official-use information.
- Approval and rejection.
- Return for correction.

The frontend communicates with the existing backend REST APIs using HTTP Basic authentication.

The page loads Vue.js and Google Fonts from public CDNs, so an internet connection is required in the browser for those external assets.

---

## 9. Authentication and Security

The application uses Spring Security with HTTP Basic authentication.

Passwords are encoded using BCrypt.

The local demonstration accounts are:

| Role | Username | Default password |
|---|---|---|
| Data Entry Officer | `entry.officer` | `ChangeMe123!` |
| Approver | `approver` | `ChangeMe123!` |

These default credentials are for local demonstration only. Override them before any shared demonstration.

Unauthenticated protected requests receive HTTP 401. Authenticated users without the required role receive HTTP 403.

The assessment implementation uses an in-memory user store. Production deployment requires integration with the client's identity provider and persistent account management.

---

## 10. REST API

All application APIs require authentication.

### Application Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/applications` | Create an application |
| PUT | `/api/applications/{id}` | Update an editable application |
| GET | `/api/applications/{id}` | Retrieve application details |
| GET | `/api/applications` | Search and paginate applications |
| POST | `/api/applications/{id}/workflow/submit` | Submit or resubmit |
| POST | `/api/applications/{id}/workflow/start-review` | Start review |
| POST | `/api/applications/{id}/official-use` | Record official-use information |
| POST | `/api/applications/{id}/workflow/approve` | Approve application |
| POST | `/api/applications/{id}/workflow/reject` | Reject application |
| POST | `/api/applications/{id}/workflow/return` | Return for correction |

### Lookup Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/lookups/counties` | Retrieve counties |
| GET | `/api/lookups/sub-counties` | Retrieve sub-counties |
| GET | `/api/lookups/locations` | Retrieve locations |
| GET | `/api/lookups/sub-locations` | Retrieve sub-locations |
| GET | `/api/lookups/villages` | Retrieve villages |
| GET | `/api/lookups/programmes` | Retrieve programmes |
| GET | `/api/lookups/sexes` | Retrieve sex options |
| GET | `/api/lookups/marital-statuses` | Retrieve marital statuses |

### Additional Endpoints

| Endpoint | Description |
|---|---|
| `/api/session` | Retrieve authenticated user information |
| `/actuator/health` | Application health |
| `/actuator/metrics` | Application metrics |
| `/v3/api-docs` | OpenAPI specification |
| `/swagger-ui.html` | Swagger UI |

Application search supports applicant name, status, date range, programme and geographical filters, together with pagination and sorting.

---

## 11. Database Design and Migrations

Flyway manages database schema changes.

Versioned migrations V1 through V6 create and configure:

- Lookup tables.
- Geographical hierarchy.
- Applications.
- Programme associations.
- Normalized telephone contacts.
- Audit events.
- Notification outbox.
- Idempotency records.
- Database constraints and audit immutability triggers.

Telephone contacts are stored as separate child records rather than comma-separated values.

The ID/passport number is handled through authenticated application endpoints and should never be written to operational logs.

---

## 12. Testing

The project includes JUnit 5 unit tests, Mockito-based service tests and Testcontainers-based MySQL integration tests.

Execute the complete test suite with:

```bash
mvn clean verify
```

### Latest verified test result

```text
Tests run:      8
Failures:       0
Errors:         0
Skipped:        0

BUILD SUCCESS
```

**Result: All 8 tests passed.**

The current test suite covers selected workflow, authorization, validation, database migration and audit immutability scenarios.

The passing result does not represent exhaustive testing of every endpoint, concurrency scenario or production failure condition.

---

## 13. Known Limitations and Future Improvements

The following areas remain outside the verified scope of this time-boxed assessment:

- Additional controller and API tests for every endpoint and workflow path.
- True two-client optimistic-locking concurrency tests.
- Transaction rollback and atomicity tests for all failure scenarios.
- Notification retry and failure-handling tests.
- Production email/SMS provider integration.
- Multi-instance notification outbox claiming and locking.
- Authoritative Kenyan geographical seed data.
- Production identity-provider integration.
- Production deployment configuration and operational hardening.
- Performance testing with representative production-scale data.

These items are documented as future improvements and are not claimed as completed functionality.

---

## 14. Candidate Effort Log

The assessment permits a maximum of eight hours of active candidate effort.

Record actual working time only. Do not count elapsed waiting time.

| Session | Date | Start | End | Active effort | Work completed |
|---|---|---|---|---|---|
| 1 | To be completed | | | | |
| 2 | To be completed | | | | |
| **Total** | | | | **Actual time required** | |

Complete this section using the candidate's actual working records before submission. Stop implementation when the eight-hour active-effort limit is reached.

---

## 15. Conclusion

The Social Assistance Fund assessment demonstrates a focused full-stack application workflow with emphasis on:

- Layered backend architecture.
- Business-rule enforcement.
- Role-based authorization.
- Transactional data integrity.
- Optimistic locking and idempotency.
- Auditability.
- Database migrations.
- Automated testing.
- Frontend integration.

This implementation is an assessment-focused vertical slice rather than a production-ready social assistance platform.