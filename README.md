# FinPay

FinPay is a Java 21 and Spring Boot project with three services for payments,
ledger entries and reconciliation. It stores balances in PostgreSQL and uses
a transactional outbox to publish events to Kafka. The payout provider is simulated.

## What happens when two transfers arrive at once?

[The concurrency test](core-api-service/src/test/java/org/fintech/finpay/core/integration/PaymentConcurrencyIntegrationTest.java) starts two €80 transfers from an account with €100.
It checks that one transfer succeeds, the other fails and both the balance
and the available balance end at €20. The payment service locks the account
rows in a consistent order before updating them.

[The retry test](core-api-service/src/test/java/org/fintech/finpay/core/integration/PaymentIdempotencyIntegrationTest.java) sends the same €30 payment twice with the same idempotency key.
Both responses return the same payment ID and the balance drops from €100 to €70.
Reusing the key with a different amount returns HTTP 409.

## Verification

[Passing GitHub Actions run](https://github.com/YoussefMarzoukk/finpay-recon-platform/actions/runs/33877575071) · [All CI runs](https://github.com/YoussefMarzoukk/finpay-recon-platform/actions/workflows/ci.yml)

All 76 tests passed locally on September 4, 2026. To repeat the checks, run

```bash
mvn clean verify
docker compose config
docker compose -f docker-compose.aws.yml config
```

To start the full stack locally, run

```bash
docker compose up -d --build
```

## What It Demonstrates

- Idempotent payment and payout APIs backed by PostgreSQL request hashes.
- Transactional account debits/credits with pessimistic row locks.
- Stable account lock ordering to avoid transfer deadlocks.
- Transactional outbox publishing to Kafka.
- Kafka consumer idempotency through `processed_events`.
- Dead-letter topics for malformed or repeatedly failing Kafka records.
- Immutable ledger entries plus audit records.
- External settlement CSV import and mismatch detection.
- Prometheus metrics, Grafana dashboards, health endpoints, and JSON logs.
- Docker Compose local runtime and EC2-oriented deployment artifacts.

## Architecture

```text
Client
  |
  v
core-api-service
  |-- auth, accounts, deposits, payments, payouts
  |-- PostgreSQL core_db
  |-- transactional outbox
  v
Kafka
  |
  +--> ledger-service
  |       |-- ledger entries, audit records, processed events
  |       `-- PostgreSQL ledger_db
  |
  `--> reconciliation-service
          |-- settlement import, mismatch detection, mismatch outbox
          `-- PostgreSQL recon_db

Prometheus scrapes all services and Grafana visualizes platform metrics.
```

## Modules

| Module | Responsibility |
|---|---|
| `common-events` | Shared Kafka event envelopes and payload records |
| `core-api-service` | Auth, accounts, deposits, payments, payouts, idempotency, outbox publishing |
| `ledger-service` | Kafka consumers, immutable ledger entries, audit rows, consumer idempotency, DLT handling |
| `reconciliation-service` | Settlement CSV import, reconciliation runs, mismatch detection, mismatch events |

## Tech Stack

- Java 21
- Spring Boot 3.5.x
- Spring Web MVC, Security, OAuth2 Resource Server
- Spring Data JPA, PostgreSQL, Flyway
- Kafka and Spring Kafka
- Resilience4j retry and circuit breaker
- Micrometer, Prometheus, Grafana
- Docker Compose
- JUnit 5, Mockito, Testcontainers

## Local Setup

Create a local `.env` from `.env.example`, then start the full stack:

```bash
cp .env.example .env
docker compose up -d --build
```

Service URLs:

| Service | URL |
|---|---|
| Core API Swagger | `http://localhost:8080/swagger-ui/index.html` |
| Ledger API Swagger | `http://localhost:8081/swagger-ui/index.html` |
| Reconciliation API Swagger | `http://localhost:8082/swagger-ui/index.html` |
| Kafka UI | `http://localhost:8089` |
| Prometheus | `http://localhost:9090` |
| Grafana | `http://localhost:3000` |

The local stack can seed an admin user:

```text
admin@finpay.local / AdminPassword123!
```

Disable this outside local development:

```env
SEED_ADMIN_ENABLED=false
```

## Build and Test

Fast unit/web tests:

```bash
mvn test
```

Full verification:

```bash
mvn clean verify
```

Testcontainers integration tests cover payment flow, idempotency, concurrency,
outbox publishing, ledger consumer idempotency, Kafka DLT handling, and
reconciliation.

## Core API Walkthrough

Register customers:

```http
POST /api/v1/auth/register
```

Login:

```http
POST /api/v1/auth/login
```

Create accounts:

```http
POST /api/v1/accounts
Authorization: Bearer <customer-token>
```

Seed balance as admin:

```http
POST /api/v1/accounts/{accountId}/deposit
Authorization: Bearer <admin-token>
```

Create an idempotent payment:

```http
POST /api/v1/payments
Authorization: Bearer <customer-token>
Idempotency-Key: 7cdb8a1f-35b1-4f1d-9ad3-1d328e447db1
```

Search payments:

```http
GET /api/v1/payments?accountId=<uuid>&status=COMPLETED&from=2026-06-01&to=2026-06-06
Authorization: Bearer <customer-token>
```

Create an idempotent payout:

```http
POST /api/v1/payouts
Authorization: Bearer <customer-token>
Idempotency-Key: 741277f7-f875-4cdb-b761-ec63b47aeccb
```

## Reconciliation

Import settlement CSV:

```http
POST /api/v1/settlements/import
Authorization: Bearer <admin-token>
Content-Type: multipart/form-data
```

Start a reconciliation run:

```http
POST /api/v1/reconciliation/runs
Authorization: Bearer <admin-token>
```

Get mismatches:

```http
GET /api/v1/reconciliation/mismatches?runId=<uuid>
Authorization: Bearer <admin-token>
```

## Kafka Topics

- `audit.event.v1`
- `payment.created.v1`
- `payment.completed.v1`
- `payment.failed.v1`
- `payout.requested.v1`
- `payout.completed.v1`
- `payout.failed.v1`
- `reconciliation.mismatch.v1`
- matching `.DLT` topics for each event topic

## Documentation

- [Architecture](docs/architecture.md)
- [API examples](docs/api-examples.md)
- [Reconciliation CSV format](docs/reconciliation-format.md)
- [Milestone status](docs/milestone-status.md)
- [CV and interview notes](docs/cv.md)
- [AWS EC2 deployment](docs/aws-deployment.md)

## AWS EC2

The EC2-first deployment artifacts are in:

- `docker-compose.aws.yml`
- `infra/aws/nginx.conf`
- `infra/aws/ec2-user-data.sh`
- `docs/aws-deployment.md`

The AWS compose file keeps PostgreSQL, Redis, Kafka, Prometheus, and service
ports private behind Nginx or local-only bindings. Put real production values in
`.env` on the instance before starting the stack.
