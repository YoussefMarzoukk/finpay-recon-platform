# Interview Notes

## What This Project Demonstrates

- Idempotent payment APIs backed by PostgreSQL.
- Transactional debit/credit updates with row-level locks.
- Transactional outbox for reliable Kafka publishing.
- Kafka consumer idempotency with `processed_events`.
- Dead-letter topics for malformed or repeatedly failing events.
- Immutable ledger entries and audit records.
- Settlement reconciliation with mismatch detection.
- Prometheus/Grafana observability.

## Why Use an Outbox

The business transaction and event publishing cannot be made atomic by sending
directly to Kafka from the service method. The outbox stores the event in the
same database transaction as the state change. A background publisher can retry
until Kafka accepts the event.

## How Duplicate Payments Are Prevented

Clients must send an `Idempotency-Key`. The service stores the user ID, key,
request hash, response body, and HTTP status. The same key and same request body
return the stored response. The same key with a different request body returns
409 Conflict.

## How Overdrafts Are Prevented

The payment service locks both account rows with `PESSIMISTIC_WRITE` before
checking available balance and moving money. Locks are acquired in stable UUID
order to avoid deadlocks between opposite-direction transfers.

## Why Not Use `double` for Money

Binary floating point cannot exactly represent common decimal values. The code
uses `BigDecimal` with two decimal places for deterministic money arithmetic.

## What Happens If Kafka Is Down

Outbox rows remain `NEW` or `FAILED`. The publisher records the error, schedules
a later retry, and leaves the business transaction committed.

## What Happens If A Consumer Sees The Same Event Twice

The consumer inserts the event ID into `processed_events` with `ON CONFLICT DO
NOTHING`. If the insert does not happen, the consumer skips the event.

## What Reconciliation Means Here

Reconciliation compares internal completed payments/payouts against an external
settlement CSV. It flags missing internal transactions, missing external
settlements, amount mismatches, currency mismatches, status mismatches, and
duplicate external references.
