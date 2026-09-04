#!/usr/bin/env bash
set -euo pipefail

BOOTSTRAP_SERVER="${KAFKA_BOOTSTRAP_SERVER:-kafka:29092}"

topics=(
  audit.event.v1
  payment.created.v1
  payment.completed.v1
  payment.failed.v1
  payout.requested.v1
  payout.completed.v1
  payout.failed.v1
  reconciliation.mismatch.v1
  audit.event.v1.DLT
  payment.created.v1.DLT
  payment.completed.v1.DLT
  payment.failed.v1.DLT
  payout.requested.v1.DLT
  payout.completed.v1.DLT
  payout.failed.v1.DLT
  reconciliation.mismatch.v1.DLT
)

for topic in "${topics[@]}"; do
  kafka-topics \
    --bootstrap-server "${BOOTSTRAP_SERVER}" \
    --create \
    --if-not-exists \
    --topic "${topic}" \
    --partitions 3 \
    --replication-factor 1
done
