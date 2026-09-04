# Milestone Status

Checked against `finpay_reconciliation_project_blueprint.md`.

Last local verification: September 4, 2026.

```bash
mvn clean verify
docker compose config
docker compose -f docker-compose.aws.yml config
```

Verification result:

- Maven reactor build: success.
- Tests: 76 run, 0 failures, 0 errors, 0 skipped.
- Testcontainers: PostgreSQL and Kafka integration tests ran successfully.
- Local Docker Compose config: valid.
- AWS Docker Compose config: valid when used with a populated `.env`; running it
  without `.env` prints expected warnings for missing production secrets.

## Summary

| Milestone | Status | Evidence |
|---|---|---|
| 0. Repo setup | Complete | Multi-module Maven build, Docker Compose, Redis/PostgreSQL/Kafka/Kafka UI, README, CI workflow. |
| 1. Core identity/auth | Complete | Register, login, refresh token, JWT security, `/me`, auth tests. |
| 2. Accounts and deposits | Complete | Account migration/entity/repository/API, pessimistic lock, admin deposit, account tests. |
| 3. Idempotency module | Complete | PostgreSQL-backed idempotency keys, request hashing, TTL, replay/conflict tests. |
| 4. Payment flow | Complete | Transactional debit/credit, stable account lock order, failed payment recording, payment tests. |
| 5. Outbox and Kafka publishing | Complete | Outbox table, factory, scheduled publisher, topic script, publisher unit and integration tests. |
| 6. Ledger service | Complete | Ledger/audit/processed-event tables, consumers, idempotent processing, query API, tests. |
| 7. Payout flow | Complete | Simulated provider, retry/circuit breaker, debit/refund behavior, payout events, payout tests. |
| 8. Reconciliation service | Complete | CSV import, internal core candidate API, mismatch detection, mismatch outbox, reconciliation tests. |
| 9. Retry and DLT | Complete | Kafka `DefaultErrorHandler`, DLT recoverer, DLT topics, DLT integration test. |
| 10. Observability | Complete | Actuator health/prometheus, Micrometer counters/gauges, JSON console logs, Prometheus config, Grafana dashboard, alerts. |
| 11. Test hardening | Complete | `mvn clean verify` passes with 76 tests. |
| 12. AWS deployment | Artifact-ready | AWS compose, Nginx config, EC2 user-data/docs, manual GitHub Actions deploy workflow. Actual deployment requires AWS credentials and EC2 access. |

## Remaining Manual Proof

These are operational checks, not missing code modules:

1. Start the full local stack:

   ```bash
   cp .env.example .env
   docker compose up -d --build
   ```

2. Verify browser/API surfaces:

   - Core Swagger: `http://localhost:8080/swagger-ui/index.html`
   - Ledger Swagger: `http://localhost:8081/swagger-ui/index.html`
   - Reconciliation Swagger: `http://localhost:8082/swagger-ui/index.html`
   - Kafka UI: `http://localhost:8089`
   - Prometheus: `http://localhost:9090`
   - Grafana: `http://localhost:3000`

3. Run the demo flow end to end:

   - register/login;
   - create two accounts;
   - deposit as admin;
   - create an idempotent payment;
   - confirm Kafka events;
   - confirm ledger entries;
   - import a settlement CSV;
   - run reconciliation and inspect mismatches;
   - publish a malformed Kafka event and inspect the DLT.

4. Deploy to EC2 using `docs/aws-deployment.md` and confirm Nginx routes,
   service health, and private infrastructure ports.
