# API Examples

All authenticated examples use:

```http
Authorization: Bearer <token>
Content-Type: application/json
```

## Auth

Register:

```http
POST /api/v1/auth/register
```

```json
{
  "fullName": "Youssef Marzouk",
  "email": "youssef@example.com",
  "password": "StrongPassword123!"
}
```

Login:

```http
POST /api/v1/auth/login
```

```json
{
  "email": "youssef@example.com",
  "password": "StrongPassword123!"
}
```

Refresh access token:

```http
POST /api/v1/auth/refresh
```

```json
{
  "refreshToken": "<refresh-token>"
}
```

## Accounts

Create wallet:

```http
POST /api/v1/accounts
```

```json
{
  "currency": "EUR",
  "accountType": "WALLET"
}
```

Deposit as admin:

```http
POST /api/v1/accounts/{accountId}/deposit
```

```json
{
  "amount": "100.00",
  "currency": "EUR",
  "description": "Initial funding"
}
```

## Payments

Create payment:

```http
POST /api/v1/payments
Idempotency-Key: 7cdb8a1f-35b1-4f1d-9ad3-1d328e447db1
```

```json
{
  "sourceAccountId": "11111111-1111-1111-1111-111111111111",
  "destinationAccountId": "22222222-2222-2222-2222-222222222222",
  "amount": "40.00",
  "currency": "EUR",
  "description": "Transfer"
}
```

Search payments:

```http
GET /api/v1/payments?accountId=<uuid>&status=COMPLETED&from=2026-06-01&to=2026-06-06
```

## Payouts

Create payout:

```http
POST /api/v1/payouts
Idempotency-Key: 741277f7-f875-4cdb-b761-ec63b47aeccb
```

```json
{
  "sourceAccountId": "11111111-1111-1111-1111-111111111111",
  "amount": "25.00",
  "currency": "EUR",
  "externalBankAccount": "DE89370400440532013000"
}
```

## Ledger

Get account ledger:

```http
GET /api/v1/ledger/accounts/{accountId}/entries
```

## Reconciliation

Import CSV:

```http
POST /api/v1/settlements/import
Content-Type: multipart/form-data
```

Start run:

```http
POST /api/v1/reconciliation/runs
```

```json
{
  "from": "2026-06-01T00:00:00Z",
  "to": "2026-06-06T23:59:59Z"
}
```

Get mismatches:

```http
GET /api/v1/reconciliation/mismatches?runId=<uuid>
```
