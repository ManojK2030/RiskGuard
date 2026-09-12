# RiskGuard

**A multi-tenant financial risk screening REST API** built to mirror real-world fintech compliance platforms — designed, built, and secured from the ground up with production-grade patterns.

---

## Overview

RiskGuard screens financial entities (transactions, customer profiles, applications) for risk using a configurable, rule-based scoring engine. Every action is audit-logged, access is role-gated, and the scoring logic is built to be extended without touching existing code.

Think of it as a compact version of what platforms like risk screening and compliance monitoring tools do under the hood: submit an entity → run it through scoring strategies → flag or clear it → log everything for audit.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.3.x |
| Security | Spring Security, JWT (jjwt 0.12.6), BCrypt |
| Persistence | Spring Data JPA / Hibernate, MySQL |
| Connection Pooling | HikariCP |
| API Docs | springdoc-openapi (Swagger) |
| Testing | JUnit 5, Mockito |
| Build | Maven |
| Deployment (planned) | Docker, AWS EC2 |

## Architecture & Design Patterns

RiskGuard deliberately applies classic design patterns where they solve a real problem — not for decoration:

- **Strategy Pattern** — `ScoringStrategy` interface with independent implementations (`ThresholdCheckStrategy`, `VelocityCheckStrategy`, `BlacklistCheckStrategy`). New risk rules are added as new strategy classes without modifying existing scoring logic — an open/closed principle in practice.
- **Builder Pattern** — `AuditRecordBuilder` constructs audit trail entries with a clear, readable API instead of telescoping constructors.
- **Factory Pattern** — Creates the correct `RiskEntity` subtype based on entity type at submission time.

## Core Domain Model

```
User (ADMIN / ANALYST / VIEWER)
   └── submits → RiskEntity (TRANSACTION / CUSTOMER / APPLICATION)
                     └── scored by → ScoringStrategy → RiskScore (LOW / MEDIUM / HIGH / CRITICAL)
                     └── every action → AuditRecord
```

Five core tables: `users`, `risk_entities`, `risk_scores`, `scoring_rules`, `audit_records` — with foreign keys and strategic indexing on frequently-queried fields (`status`, `submitted_by`, `risk_entity_id`, `timestamp`).

## Security

- Stateless JWT authentication — no server-side session state
- Passwords hashed with BCrypt, never stored or logged in plaintext
- Role-based access control via `@PreAuthorize` (ADMIN / ANALYST / VIEWER)
- Custom `AuthenticationEntryPoint` for correct 401 (unauthenticated) vs 403 (unauthorized) responses
- Secrets (DB credentials, JWT signing key) externalized via environment variables — never committed to source control. See `application-example.yaml` for the expected configuration shape.

## API Endpoints

18 endpoints across 5 resource groups:

| Group | Endpoints |
|---|---|
| **Auth** | Register, Login (returns JWT) |
| **Risk Entities** | Submit, list (role-filtered), get by ID, filter by status, soft delete (Admin) |
| **Scoring** | Trigger scoring, view score history, dashboard summary stats, manual status override (Admin) |
| **Scoring Rules** | Full CRUD (Admin only) — configurable rules without redeploying |
| **Audit** | View audit trail, view audit trail per entity |

Full interactive documentation available via Swagger/OpenAPI once the app is running (`/swagger-ui.html`).

## Getting Started

### Prerequisites
- Java 17+
- Maven
- MySQL 8+

### Setup

1. Clone the repo:
   ```bash
   git clone https://github.com/ManojK2030/riskguard.git
   cd riskguard
   ```

2. Create your local config — copy `applicationExample.yaml` to `application.yaml` in `src/main/resources/` and fill in real values, **or** set the following environment variables:
   ```bash
   export DB_USERNAME=your_db_username
   export DB_PASSWORD=your_db_password
   export JWT_SECRET=your_long_random_secret
   ```

3. Create the MySQL database and run the schema (see `/schema` if included, or let Hibernate validate against your existing schema — `ddl-auto` is set to `validate`, not `update`, so the schema must exist first).

4. Run the app:
   ```bash
   ./mvnw spring-boot:run
   ```

5. App runs on `http://localhost:8080`. Swagger UI at `http://localhost:8080/swagger-ui.html`.

## Roadmap

- [ ] Project setup, schema, entities, repositories
- [ ] JWT authentication + Spring Security
- [ ] RiskEntity CRUD with role-based access
- [ ] Scoring engine (Strategy pattern) + configurable scoring rules
- [ ] Audit logging (Builder pattern + Spring AOP)
- [ ] JUnit/Mockito test suite
- [ ] Performance/load testing
- [ ] Database query optimization
- [ ] Docker + EC2 deployment

## Author

**Manoj K** — B.Tech Computer Science, KSIT Bengaluru (2026)
Built as a portfolio project to demonstrate production-oriented backend engineering: security, extensible design patterns, and measurable performance.
