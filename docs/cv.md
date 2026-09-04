# CV and Interview Notes

## Repository Description

Event-driven fintech payment and reconciliation platform built with Java 21,
Spring Boot, PostgreSQL, Kafka, Docker Compose, Prometheus, Grafana, and
Testcontainers.

## CV Bullet Options

Use one of these depending on available space:

- Built a Java/Spring Boot payment and reconciliation platform with
  idempotent payment/payout APIs, PostgreSQL row-level locking, transactional
  outbox publishing to Kafka, immutable ledger consumers, settlement mismatch
  detection, Prometheus/Grafana observability, Docker Compose, and
  Testcontainers integration tests.

- Implemented an event-driven fintech backend with safe account transfers,
  persistent idempotency keys, Kafka outbox events, consumer de-duplication,
  dead-letter handling, ledger/audit storage, and reconciliation workflows.

- Designed and tested a multi-service payment system using Spring Boot,
  PostgreSQL, Kafka, Flyway, Docker, Micrometer, and JUnit/Testcontainers.

## Strong Interview Framing

The project focuses on correctness and reliability in payment workflows:

- Money movement uses `BigDecimal`, validation, and database transactions.
- Account debits and credits use pessimistic row locks.
- Transfers lock account rows in stable UUID order to reduce deadlock risk.
- Payment and payout creation require an `Idempotency-Key`.
- Idempotency stores request hash, response body, status, lock expiry, and TTL
  in PostgreSQL so retries survive process restarts.
- Business services write outbox rows in the same transaction as state changes.
- Scheduled outbox publishers retry Kafka publication without rolling back the
  original business transaction.
- Ledger consumers persist processed event IDs before applying side effects, so
  duplicate Kafka messages do not duplicate ledger rows.
- Kafka listener failures retry and then publish to matching `.DLT` topics.
- Reconciliation compares imported settlement CSV rows against completed
  internal payments/payouts and records missing or mismatched transactions.

## Honest Scope

- The payout provider is simulated.
- The EC2 deployment files are ready, but actual cloud deployment requires an
  AWS instance, secrets, and a final live smoke test.
- This is not a PCI-compliant production payment processor; it is a backend
  engineering portfolio project focused on fintech reliability patterns.

## Current Verification

Verified locally on September 4, 2026:

```bash
mvn clean verify
docker compose config
docker compose -f docker-compose.aws.yml config
```

Result: 76 tests run, 0 failures, 0 errors, 0 skipped.
