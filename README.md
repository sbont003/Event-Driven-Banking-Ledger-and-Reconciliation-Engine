# Event-Driven Banking Ledger and Reconciliation Engine

Full-stack financial ledger platform that records deposits, withdrawals, transfers, fees and reversals using **immutable double-entry** postings.

> Posted ledger entries are never edited or deleted. Corrections create linked **reversal** journals. The MVP uses an in-process transactional outbox (Kafka/Debezium deferred).

## Stack

- Java 21, Spring Boot 3, Spring Security (JWT), Spring Data JPA
- H2 (local) / PostgreSQL-ready
- React-ready static ops UI at `/`
- Docker Compose
- JUnit + MockMvc tests

## Quick start

```bash
export JAVA_HOME="$HOME/.local/jdk/jdk-21.0.11+10/Contents/Home"   # if using local Temurin
export PATH="$JAVA_HOME/bin:$HOME/.local/maven/apache-maven-3.9.9/bin:$PATH"

cd backend
mvn spring-boot:run
```

Open http://localhost:8080/

### Demo users

| Email | Password | Role |
|-------|----------|------|
| ops@ledger.local | ops123 | OPS_ANALYST |
| manager@ledger.local | mgr123 | OPS_MANAGER |
| finance@ledger.local | fin123 | FINANCE |
| customer@ledger.local | cust123 | CUSTOMER |
| admin@ledger.local | admin123 | ADMIN |

Seeded accounts: **ACC-1001** (checking), **ACC-2008** (savings), plus internal **ACC-CASH**.

Demo transfer: ACC-1001 → ACC-2008 **$500** (reference `Monthly rent`) — reconciliation intentionally flags an external **AMOUNT mismatch** ($500 vs $550).

## Key APIs

```http
POST /api/v1/auth/login
GET  /api/v1/accounts
GET  /api/v1/accounts/{id}/balance
POST /api/v1/transactions/deposits
POST /api/v1/transactions/withdrawals
POST /api/v1/transactions/transfers   # requires Idempotency-Key header
POST /api/v1/transactions/{id}/reversal-requests
GET  /api/v1/ledger/journals/{journalId}
GET  /api/v1/ledger/trial-balance
POST /api/v1/reconciliation/runs
GET  /api/v1/reconciliation/exceptions
```

## Tests

```bash
cd backend && mvn test
```

## MVP vs advanced

**Included now:** accounts, deposit/withdraw/transfer, double-entry ledger, idempotency, reversals, basic reconciliation, JWT/RBAC, audit, Docker, tests.

**Next:** Kafka + Debezium outbox CDC, Redis balance projection, maker-checker UI, Prometheus/Grafana, AWS.
