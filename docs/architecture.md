# Architecture

FinPay is split into three Spring Boot services plus one shared event module.

## Runtime Components

```text
core-api-service
  PostgreSQL: core_db
  Publishes: audit.event.v1, payment.*, payout.*

ledger-service
  PostgreSQL: ledger_db
  Consumes: audit.event.v1, payment.*, payout.*, reconciliation.mismatch.v1

reconciliation-service
  PostgreSQL: recon_db
  Calls: core internal settlement-candidates API
  Publishes: reconciliation.mismatch.v1
```

Kafka is the asynchronous boundary between user-facing money movement and
downstream ledger/audit/reconciliation processing.

## Core Service

Core owns synchronous business actions:

- user registration, login, JWT refresh;
- customer accounts;
- admin deposits;
- internal payments;
- external payouts through a fake provider;
- PostgreSQL-backed idempotency;
- transactional outbox rows.

Core does not write ledger tables directly. It writes state changes to its own
database and records outbox events in the same transaction.

## Ledger Service

Ledger consumes events and stores:

- immutable ledger entries;
- audit events;
- processed event IDs.

Processed IDs make consumers idempotent. A duplicate Kafka event does not create
duplicate ledger entries.

## Reconciliation Service

Reconciliation imports external settlement CSV rows, fetches completed internal
transactions from core, detects mismatches, stores mismatch records, and emits
`reconciliation.mismatch.v1` events.

## Reliability

- Money updates run in database transactions.
- Account rows are locked with `PESSIMISTIC_WRITE` during debits/credits.
- Payment requests lock source and destination accounts in stable UUID order.
- Idempotency keys are stored in PostgreSQL with request hashes and responses.
- Outbox publishers use `FOR UPDATE SKIP LOCKED` to safely process batches.
- Kafka listener failures retry and then publish to matching `.DLT` topics.
