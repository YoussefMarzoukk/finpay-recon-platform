# Reconciliation CSV Format

Settlement files must be UTF-8 CSV with this exact header:

```csv
external_reference,internal_transaction_id,transaction_type,amount,currency,status,settled_at
```

Example:

```csv
external_reference,internal_transaction_id,transaction_type,amount,currency,status,settled_at
EXT-001,4f6c5b15-f4e1-4e1a-a9f4-e4f991d331f1,PAYMENT,100.00,EUR,COMPLETED,2026-06-06T10:05:00Z
EXT-002,0f4622a4-cd1d-4d3a-b416-23bc3bb9fd80,PAYOUT,250.00,EUR,COMPLETED,2026-06-06T10:06:00Z
```

## Columns

| Column | Required | Notes |
|---|---|---|
| `external_reference` | yes | Provider reference; duplicates are reported |
| `internal_transaction_id` | no | Payment or payout UUID; blank rows are treated as missing internal transactions |
| `transaction_type` | yes | `PAYMENT` or `PAYOUT` |
| `amount` | yes | Decimal with two fractional digits |
| `currency` | yes | `EUR` in the MVP |
| `status` | yes | Compared with internal transaction status |
| `settled_at` | yes | ISO-8601 instant, for example `2026-06-06T10:05:00Z` |

## Detected Mismatches

- missing internal transaction;
- missing external settlement;
- amount mismatch;
- currency mismatch;
- status mismatch;
- duplicate external reference.

Each mismatch is stored in `reconciliation_mismatches` and published as
`reconciliation.mismatch.v1` through the reconciliation outbox.
