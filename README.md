# RiskGuard

**A financial risk screening REST API** built with Java 17 and Spring Boot: JWT authentication, role-based access control (Admin / Analyst / Viewer), a configurable rule-based scoring engine, and a full audit trail.

[![CI](https://github.com/ManojK2030/RiskGuard/actions/workflows/ci.yml/badge.svg)](https://github.com/ManojK2030/RiskGuard/actions/workflows/ci.yml)

---

## Overview

RiskGuard screens financial entities (transactions, customer profiles, applications) for risk:

```
submit entity  ->  run every active scoring rule  ->  weighted overall score  ->  FLAGGED / SCORED  ->  audit log
```

Analysts submit and score entities, admins configure the scoring rules and review or override results, and viewers have read-only access. Every state change is written to an audit trail with the acting user, the entity, and the client IP.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.1 (Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation) |
| Security | Stateless JWT (jjwt 0.12), BCrypt, `@PreAuthorize` method security |
| Persistence | Hibernate / JPA, MySQL 8, HikariCP |
| API docs | springdoc-openapi 3 (Swagger UI) |
| Testing | JUnit 5, Mockito, AssertJ, Spring MockMvc, H2 (in-memory, for tests only) |
| Build / run | Maven, Docker, Docker Compose, GitHub Actions CI |

## Project Structure

```
src/main/java/com/riskguard
├── controller   REST endpoints (thin: validation + delegation)
├── service      business logic and transaction boundaries
├── repository   Spring Data JPA repositories
├── entity       JPA entities (User, RiskEntity, RiskScore, ScoringRule, AuditRecord)
├── dto          request/response objects (entities are never returned directly)
├── strategy     scoring strategies (Strategy pattern)
├── audit        AuditRecordBuilder (Builder pattern)
├── security     JWT service + filter, UserPrincipal, CurrentUser
├── exception    custom exceptions + global @RestControllerAdvice
└── config       security, OpenAPI, bootstrap admin
src/main/resources
├── application.yaml   all secrets read from environment variables
├── schema.sql         tables, foreign keys and indexes (idempotent)
└── data.sql           default scoring rules
```

## Design Decisions

- **Strategy pattern: scoring engine.** `ScoringStrategy` is implemented by `ThresholdCheckStrategy`, `VelocityCheckStrategy` and `BlacklistCheckStrategy`. Spring injects every implementation into `ScoringService`, which maps each one by rule type. To add a new risk rule you write one new class and change no existing code (open/closed principle).
- **Configurable rules.** Rule type, threshold, weight and active flag live in the `scoring_rules` table, and admins change them through the API without redeploying. The overall score is a weighted average: `sum(score_i x weight_i) / sum(weight_i)`. A score of 70 or more flags the entity.
- **Builder pattern: audit records.** `AuditRecordBuilder` builds audit entries and checks required fields (action, performedBy) before building.
- **Static factory methods: DTO mapping.** `XxxResponse.fromEntity(...)` keeps the entity-to-DTO mapping in one place. JPA entities are never serialized directly.
- **Transactions.** Each write runs in one `@Transactional` service method, and the audit row joins the same transaction. A scoring run therefore saves all its scores, the new status and its audit record together, or none of them.
- **Soft delete.** Deleting an entity sets a `deleted` flag instead of removing the row, so the audit trail's foreign keys stay valid. Every read query filters out deleted rows.
- **Consistent errors.** A global `@RestControllerAdvice` maps exceptions to JSON errors with the right status: 400 validation, 401 bad credentials or token, 403 wrong role, 404 not found, 409 duplicate.

## Security

- **Stateless JWT.** No server-side session. `JwtAuthenticationFilter` checks the token's signature and expiry on every request. It also reloads the user from the database, so a role change takes effect on the user's next request.
- **BCrypt.** Passwords are stored only as BCrypt hashes.
- **Self-registration always creates a VIEWER.** Only an ADMIN can promote users (`PUT /api/admin/users/{id}/role`). The first admin is created at startup from the `ADMIN_USERNAME` / `ADMIN_PASSWORD` environment variables.
- **Role-based access.** Enforced with `@PreAuthorize` on each controller. The integration tests check the 401 vs 403 behaviour.
- **Secrets from the environment.** The JWT secret and DB credentials are read from environment variables, and the app refuses to start with a JWT secret shorter than 256 bits.

## Performance

- **N+1 fix.** List endpoints map each entity to a DTO that includes the submitter's username. With a lazy `@ManyToOne`, that meant one extra `SELECT` per row (1 + N queries per page). The repositories now use `@EntityGraph` to join-fetch the submitter, so a page costs **2 queries (rows + count) whatever its size**. `NPlusOneQueryTest` checks this with Hibernate statistics.
- **Indexes** on the filtered and joined columns: `status`, `submitted_by`, `(source_account, created_at)` for the 24-hour velocity check, `risk_entity_id`, and the audit `entity_id` and `timestamp`.
- **Pagination** on list endpoints (`?page=&size=&sort=`), with a page-size cap of 100.
- **Smaller wins.** Batched inserts for score rows, a single `GROUP BY` query for the dashboard counts, `open-in-view` disabled, and read-only transactions for reads.

## API Endpoints

Interactive docs: `http://localhost:8080/swagger-ui.html`. Click **Authorize** and paste the token from `/api/auth/login`.

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register (always as VIEWER), returns JWT |
| POST | `/api/auth/login` | Public | Log in, returns JWT |
| POST | `/api/risk-entities` | Analyst, Admin | Submit an entity (status `PENDING`) |
| GET | `/api/risk-entities?status=&page=&size=` | All roles | Paginated list, optional status filter |
| GET | `/api/risk-entities/{id}` | All roles | Get one entity |
| POST | `/api/risk-entities/{id}/score` | Analyst, Admin | Run all active rules; returns overall score + breakdown |
| GET | `/api/risk-entities/{id}/scores` | All roles | Score history |
| PUT | `/api/risk-entities/{id}/status?status=` | Admin | Manual status override |
| DELETE | `/api/risk-entities/{id}` | Admin | Soft delete |
| GET | `/api/dashboard/summary` | All roles | Totals and counts per status |
| GET / POST | `/api/scoring-rules` | Admin | List / create rules |
| GET / PUT / DELETE | `/api/scoring-rules/{id}` | Admin | Read / update / delete a rule |
| GET | `/api/audit?page=&size=` | Admin | Full audit trail (paginated) |
| GET | `/api/audit/entity/{id}` | Analyst, Admin | Audit trail for one entity |
| GET | `/api/admin/users` | Admin | List users |
| PUT | `/api/admin/users/{id}/role` | Admin | Change a user's role |
| GET | `/actuator/health` | Public | Health check |

## Getting Started

### Option A: Docker Compose (MySQL + app)

```bash
docker compose up --build
```

Open `http://localhost:8080/swagger-ui.html` and log in with `admin` / `ChangeMe123!`. These are local demo defaults: override them with `ADMIN_PASSWORD`, `DB_PASSWORD` and `JWT_SECRET`.

### Option B: Run locally

Prerequisites: Java 17+, MySQL 8.

```bash
export DB_USERNAME=root
export DB_PASSWORD=your_password
export JWT_SECRET=$(openssl rand -base64 48)
export ADMIN_USERNAME=admin
export ADMIN_PASSWORD=ChangeMe123!
./mvnw spring-boot:run
```

The database is created if it is missing (`createDatabaseIfNotExist`). On startup `schema.sql` and `data.sql` create the tables and default rules (both are safe to re-run), and Hibernate then only *validates* the mapping (`ddl-auto: validate`).

### Run the tests

```bash
./mvnw test
```

The tests need no database: they use H2 in memory. The suite covers unit tests for each strategy and for the scoring aggregation, auth service tests, and MockMvc integration tests for the security rules (401 / 403 / role checks) and the full submit, score, audit and delete flow. It also includes the N+1 query-count regression test.

## Example

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"ChangeMe123!"}' | jq -r .token)

curl -s -X POST localhost:8080/api/risk-entities -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"entityType":"TRANSACTION","amount":25000,"currency":"INR","sourceAccount":"ACC-1","destinationAccount":"ACC-FRAUD-99"}'

curl -s -X POST localhost:8080/api/risk-entities/1/score -H "Authorization: Bearer $TOKEN"
# {"entityId":1,"overallScore":77,"overallRiskLevel":"HIGH","newStatus":"FLAGGED","breakdown":[...]}
```

## Known Limitations / Next Steps

- The blacklist is a hard-coded set in `BlacklistCheckStrategy`. It should become an admin-managed table.
- There are no refresh tokens or token revocation: a JWT stays valid until it expires (1 hour by default).
- Scoring runs synchronously in the request. At higher volume it could move to a message queue with asynchronous workers.
- Planned: deployment to AWS EC2, and load testing to measure latency at scale.

## Author

**Manoj K**: B.E. Computer Science & Design, K.S. Institute of Technology, Bengaluru (2026)
