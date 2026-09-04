# Event-Driven Fintech Payment & Reconciliation System

**Target role signal:** Java/Spring Boot Backend Engineer with production mindset, Kafka/event-driven systems, strong testing discipline, Docker, and AWS deployment.

**Project name suggestion:** `finpay-recon-platform`

**Recommended final CV title:** Event-Driven Payment & Reconciliation Platform

---

## 1. Main decision

Build a payment-processing backend, not a generic banking app.

A normal “personal finance app” is too common. This project should prove that you can handle the hard parts of backend engineering:

- money movement;
- transactional integrity;
- idempotency;
- Kafka events;
- retries and dead-letter topics;
- audit logging;
- reconciliation;
- testing with real containers;
- Dockerized local development;
- AWS deployment;
- basic monitoring.

Do not start with six microservices. That is how many portfolio projects die unfinished.

Use **three deployable Spring Boot services** and multiple internal business modules:

1. `core-api-service`
   - identity/authentication;
   - accounts/wallets;
   - payments;
   - payouts;
   - idempotency;
   - transactional outbox;
   - REST APIs.

2. `ledger-service`
   - consumes Kafka events;
   - stores immutable ledger/audit records;
   - exposes transaction/audit query APIs;
   - implements idempotent consumers.

3. `reconciliation-service`
   - imports external settlement files;
   - compares external settlement data against internal payments/payouts;
   - detects mismatches;
   - publishes `reconciliation.mismatch.v1` events.

This is realistic enough for recruiters and still finishable.

---

## 2. What this project should prove

When a recruiter or interviewer sees the repo, they should understand that you can build and operate backend systems where failure matters.

The project must prove these points:

- You know Spring Boot beyond CRUD.
- You can design money-moving flows safely.
- You understand Kafka producers, consumers, ordering, retries, and dead-letter handling.
- You can avoid duplicate payments using idempotency keys.
- You can protect account balance updates using database transactions and locking.
- You can test with PostgreSQL/Kafka/Redis using Testcontainers.
- You can run the whole system with Docker Compose.
- You can deploy it to AWS and explain the tradeoffs.
- You can observe it using logs, health checks, Prometheus, and Grafana.

---

## 3. Final tech stack

Use this exact stack unless you have a strong reason not to:

### Backend

- Java 21
- Spring Boot 3.5.x
- Spring Web MVC
- Spring Security
- Spring Data JPA
- Hibernate
- Bean Validation
- Spring Kafka
- Spring Actuator
- Micrometer Prometheus registry
- Flyway
- Resilience4j
- SpringDoc OpenAPI

### Infrastructure

- PostgreSQL
- Redis
- Apache Kafka
- Docker
- Docker Compose
- Prometheus
- Grafana
- GitHub Actions
- AWS EC2 for portfolio deployment
- Optional later: AWS ECR + ECS Fargate + RDS + MSK/managed Kafka

### Testing

- JUnit 5
- Mockito
- AssertJ
- Spring Boot Test
- Testcontainers
- PostgreSQL Testcontainer
- Kafka Testcontainer
- Redis Testcontainer or embedded substitute
- RestAssured or WebTestClient
- spring-kafka-test

---

## 4. Prerequisites

### Programs to install locally

Install these first:

1. JDK 21
   - Use Eclipse Temurin or another OpenJDK distribution.
   - Verify:
     ```bash
     java -version
     ```

2. Maven 3.9+
   - Verify:
     ```bash
     mvn -version
     ```

3. Git
   - Verify:
     ```bash
     git --version
     ```

4. Docker Desktop or Docker Engine + Docker Compose
   - Verify:
     ```bash
     docker --version
     docker compose version
     docker ps
     ```

5. IntelliJ IDEA
   - Community is enough.
   - Ultimate is better for Spring, but not required.

6. Postman, Insomnia, or Bruno
   - Use one API client only.
   - Do not waste time comparing them.

7. DBeaver
   - For PostgreSQL inspection.

8. AWS CLI v2
   - Verify:
     ```bash
     aws --version
     aws configure list
     ```

9. Optional but useful:
   - k6 for load testing;
   - jq for terminal JSON formatting;
   - Terraform later, not in MVP.

### Knowledge prerequisites

Before coding, revise only these areas:

- Java records, enums, BigDecimal, Optional, exceptions.
- Spring controllers, services, repositories, configuration.
- `@Transactional`.
- JPA entity relationships and optimistic/pessimistic locking.
- PostgreSQL indexes and transactions.
- Kafka topics, partitions, consumer groups, offsets.
- Docker Compose basics.
- JWT basics.
- Basic AWS EC2/security group concepts.

Do not pause the project to “master everything.” Learn each part when you implement it.

---

## 5. Scope

### MVP scope

The MVP must include:

1. User registration/login.
2. JWT access token.
3. Refresh token.
4. Account creation.
5. Deposit money into an account.
6. Internal account-to-account payment.
7. Payout to a simulated external bank provider.
8. Idempotency key for payment and payout APIs.
9. Kafka events for payment/payout lifecycle.
10. Transactional outbox for reliable event publishing.
11. Ledger service consuming events.
12. Audit log.
13. External settlement CSV import.
14. Reconciliation run.
15. Reconciliation mismatch detection.
16. Retry and dead-letter topic handling.
17. Docker Compose local environment.
18. Integration tests with Testcontainers.
19. Prometheus metrics.
20. Grafana dashboard.
21. GitHub Actions CI.
22. AWS EC2 deployment.

### Stretch scope

Only after MVP:

1. Role-based admin APIs.
2. Fraud/risk rules.
3. PDF statements.
4. k6 load test.
5. ECS Fargate deployment.
6. Terraform.
7. OpenTelemetry tracing.
8. Schema Registry.
9. Debezium outbox instead of polling outbox.
10. Multi-currency FX rates.

Do not build stretch features before the MVP works end-to-end.

---

## 6. Business requirements

### BR-001: User registration

A user can register with:

- full name;
- email;
- password.

Rules:

- email must be unique;
- password must be hashed;
- password must never be stored as plain text;
- default role is `CUSTOMER`.

### BR-002: Login

A user can login with email/password.

System returns:

- JWT access token;
- refresh token;
- expiry metadata.

### BR-003: Account creation

A user can create one or more accounts.

Account fields:

- account ID;
- owner user ID;
- currency;
- balance;
- available balance;
- status;
- created timestamp.

Supported account statuses:

- `ACTIVE`;
- `FROZEN`;
- `CLOSED`.

For MVP, support one currency only: `EGP` or `EUR`. Use `EUR` if targeting abroad. Multi-currency is a stretch feature.

### BR-004: Deposit

An admin or seeded system user can deposit money into an account.

This is needed to create test balances.

Rules:

- amount must be positive;
- account must be active;
- operation must create an audit event.

### BR-005: Internal payment

A user can transfer money from one owned account to another active account.

Example:

Ahmed sends 100 EUR from account A to account B.

Rules:

- amount must be positive;
- source account must exist;
- destination account must exist;
- source account must be active;
- destination account must be active;
- source account must have sufficient available balance;
- source and destination cannot be the same;
- operation must be idempotent;
- balance update must be transactional;
- system must publish payment lifecycle events.

### BR-006: Payout

A user can request payout from an internal account to an external bank account.

Rules:

- amount must be positive;
- source account must be active;
- source account must have sufficient funds;
- external bank provider is simulated;
- provider call can succeed, fail, or timeout;
- failures must be retried;
- final failure must produce `payout.failed.v1`.

### BR-007: Ledger

Every completed payment, failed payment, completed payout, failed payout, deposit, and reconciliation mismatch must be auditable.

Ledger rules:

- ledger entries are append-only;
- do not update ledger entries after creation;
- duplicate Kafka events must not create duplicate ledger entries;
- all entries must include correlation ID and event ID.

### BR-008: Reconciliation

The system can import an external settlement CSV and compare it against internal completed payments/payouts.

It detects:

- missing internal transaction;
- missing external settlement;
- amount mismatch;
- currency mismatch;
- status mismatch;
- duplicate external reference.

A mismatch produces:

- database mismatch record;
- Kafka event `reconciliation.mismatch.v1`;
- visible API result.

### BR-009: Idempotency

Payment and payout creation APIs must require an `Idempotency-Key` header.

Rules:

- same key + same user + same request body returns the original response;
- same key + different request body returns HTTP 409 Conflict;
- idempotency keys expire after a configured TTL;
- final result must survive application restart, so store the idempotency record in PostgreSQL;
- Redis can be used for short-lived locks, but PostgreSQL is source of truth.

### BR-010: Observability

System must expose:

- health endpoint;
- Prometheus metrics endpoint;
- structured logs;
- correlation ID in logs;
- basic Grafana dashboard.

---

## 7. Non-functional requirements

### Reliability

- Use transactional outbox when publishing important events.
- Use idempotent consumers.
- Use retry with maximum attempts.
- Send poison messages to dead-letter topics.
- Do not lose payment events if Kafka is temporarily unavailable.

### Security

- Hash passwords with BCrypt.
- Use JWT access tokens.
- Use refresh tokens.
- Secure customer APIs.
- Only admins can seed deposits or view global reconciliation data.
- Never log passwords, tokens, or full sensitive bank details.

### Performance

MVP target:

- 100 concurrent payment requests locally without data corruption.
- Payment creation p95 below 500 ms locally, excluding provider simulation.
- Reconciliation of 10,000 settlement rows within a few seconds locally.

### Data correctness

- Use `BigDecimal`, never `double`, for money.
- Store money with fixed scale.
- Use account row locking during balance mutation.
- Store all timestamps as UTC.

### Maintainability

- Use Flyway migrations.
- Use DTOs; do not expose JPA entities directly.
- Use clear package boundaries.
- Use integration tests for important flows.
- Keep README updated.

---

## 8. Architecture

### Runtime components

```text
              +-------------------+
Client/API -->| core-api-service  |
              | auth/accounts/    |
              | payments/payouts  |
              +---------+---------+
                        |
                        | PostgreSQL core_db
                        |
                        | Redis
                        |
                        | Kafka events via outbox
                        v
                  +-----------+
                  |  Kafka    |
                  +-----+-----+
                        |
        +---------------+----------------+
        |                                |
        v                                v
+---------------+               +------------------------+
| ledger-service|               | reconciliation-service |
| audit/ledger  |               | settlement matching    |
+-------+-------+               +-----------+------------+
        |                                   |
        | PostgreSQL ledger_db              | PostgreSQL recon_db
        |                                   |
        +------------------+----------------+
                           |
                           v
                 Prometheus + Grafana
```

### Service responsibility

#### `core-api-service`

Owns the user-facing business actions:

- register/login;
- accounts;
- deposits;
- payments;
- payouts;
- idempotency;
- outbox events.

It publishes events. It does not store the final immutable ledger. That is owned by `ledger-service`.

#### `ledger-service`

Consumes events and stores immutable records.

It answers:

- what happened to this account?
- what happened to this payment?
- which event caused this ledger entry?
- has this event already been processed?

#### `reconciliation-service`

Imports external settlement files and compares them with internal payment/payout state.

It answers:

- did our internal transactions match the external provider?
- what is missing?
- what is mismatched?
- which run found the mismatch?

---

## 9. Repository structure

Create this structure:

```text
finpay-recon-platform/
├── README.md
├── docker-compose.yml
├── docker-compose.aws.yml
├── .env.example
├── .gitignore
├── pom.xml
├── docs/
│   ├── architecture.md
│   ├── api-examples.md
│   ├── aws-deployment.md
│   ├── reconciliation-format.md
│   └── interview-notes.md
├── infra/
│   ├── prometheus/
│   │   └── prometheus.yml
│   ├── grafana/
│   │   ├── dashboards/
│   │   └── provisioning/
│   ├── kafka/
│   │   └── create-topics.sh
│   └── aws/
│       ├── ec2-user-data.sh
│       └── nginx.conf
├── common-events/
│   ├── pom.xml
│   └── src/main/java/com/yourname/finpay/events/
├── core-api-service/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
├── ledger-service/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
├── reconciliation-service/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
└── .github/
    └── workflows/
        └── ci.yml
```

Use `yourname` or your real GitHub handle in the base package. Example:

```text
com.ahmed.finpay
```

---

## 10. Maven modules

Root `pom.xml` modules:

```xml
<modules>
    <module>common-events</module>
    <module>core-api-service</module>
    <module>ledger-service</module>
    <module>reconciliation-service</module>
</modules>
```

Use Spring Boot parent in the root.

Recommended version:

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.5.14</version>
    <relativePath/>
</parent>
```

Java version:

```xml
<properties>
    <java.version>21</java.version>
</properties>
```

Main dependencies per service:

### `common-events`

Use no Spring dependency unless needed.

Dependencies:

- Jackson annotations if needed.
- Jakarta validation optional.

### `core-api-service`

Dependencies:

- `spring-boot-starter-web`
- `spring-boot-starter-security`
- `spring-boot-starter-oauth2-resource-server`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-validation`
- `spring-boot-starter-actuator`
- `spring-boot-starter-data-redis`
- `spring-kafka`
- `flyway-core`
- `flyway-database-postgresql`
- `postgresql`
- `micrometer-registry-prometheus`
- `resilience4j-spring-boot3`
- `springdoc-openapi-starter-webmvc-ui`
- `common-events`
- test dependencies

### `ledger-service`

Dependencies:

- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-actuator`
- `spring-kafka`
- `flyway-core`
- `flyway-database-postgresql`
- `postgresql`
- `micrometer-registry-prometheus`
- `common-events`
- test dependencies

### `reconciliation-service`

Dependencies:

- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-validation`
- `spring-boot-starter-actuator`
- `spring-kafka`
- `flyway-core`
- `flyway-database-postgresql`
- `postgresql`
- `micrometer-registry-prometheus`
- `common-events`
- test dependencies

---

## 11. Common event model

Create this in `common-events`.

### Package

```text
com.yourname.finpay.events
```

### Classes/records

```text
EventEnvelope<T>
MoneyDto
PaymentCreatedEvent
PaymentCompletedEvent
PaymentFailedEvent
PayoutRequestedEvent
PayoutCompletedEvent
PayoutFailedEvent
ReconciliationMismatchEvent
AuditEvent
```

### `EventEnvelope<T>`

Fields:

```java
UUID eventId;
String eventType;
int eventVersion;
Instant occurredAt;
UUID correlationId;
UUID causationId;
String producer;
T payload;
```

Meaning:

- `eventId`: unique event identifier.
- `eventType`: example `payment.completed.v1`.
- `eventVersion`: start with `1`.
- `occurredAt`: UTC timestamp.
- `correlationId`: ties one business flow together.
- `causationId`: event/request that caused this event.
- `producer`: service name.
- `payload`: event-specific data.

### `MoneyDto`

Fields:

```java
BigDecimal amount;
String currency;
```

Rules:

- scale 2;
- amount positive where applicable;
- no `double`.

### Event payloads

#### `PaymentCreatedEvent`

```java
UUID paymentId;
UUID sourceAccountId;
UUID destinationAccountId;
UUID userId;
MoneyDto amount;
String status; // CREATED
```

#### `PaymentCompletedEvent`

```java
UUID paymentId;
UUID sourceAccountId;
UUID destinationAccountId;
UUID userId;
MoneyDto amount;
String status; // COMPLETED
Instant completedAt;
```

#### `PaymentFailedEvent`

```java
UUID paymentId;
UUID sourceAccountId;
UUID destinationAccountId;
UUID userId;
MoneyDto amount;
String status; // FAILED
String failureCode;
String failureReason;
Instant failedAt;
```

#### `PayoutRequestedEvent`

```java
UUID payoutId;
UUID sourceAccountId;
UUID userId;
MoneyDto amount;
String externalBankAccountMasked;
String status; // REQUESTED
```

#### `PayoutCompletedEvent`

```java
UUID payoutId;
UUID sourceAccountId;
UUID userId;
MoneyDto amount;
String providerReference;
String status; // COMPLETED
Instant completedAt;
```

#### `PayoutFailedEvent`

```java
UUID payoutId;
UUID sourceAccountId;
UUID userId;
MoneyDto amount;
String failureCode;
String failureReason;
String status; // FAILED
Instant failedAt;
```

#### `ReconciliationMismatchEvent`

```java
UUID mismatchId;
UUID reconciliationRunId;
String mismatchType;
UUID internalTransactionId;
String externalReference;
MoneyDto internalAmount;
MoneyDto externalAmount;
String details;
Instant detectedAt;
```

---

## 12. Kafka design

### Topics

Create these topics:

```text
payment.created.v1
payment.completed.v1
payment.failed.v1

payout.requested.v1
payout.completed.v1
payout.failed.v1

reconciliation.mismatch.v1

payment.created.v1.DLT
payment.completed.v1.DLT
payment.failed.v1.DLT
payout.requested.v1.DLT
payout.completed.v1.DLT
payout.failed.v1.DLT
reconciliation.mismatch.v1.DLT
```

### Partition keys

Use these keys:

| Topic | Key |
|---|---|
| `payment.created.v1` | `sourceAccountId` |
| `payment.completed.v1` | `sourceAccountId` |
| `payment.failed.v1` | `sourceAccountId` |
| `payout.requested.v1` | `sourceAccountId` |
| `payout.completed.v1` | `sourceAccountId` |
| `payout.failed.v1` | `sourceAccountId` |
| `reconciliation.mismatch.v1` | `mismatchId` |

Why:

- events for the same account should generally preserve order;
- using `sourceAccountId` helps keep account-related events ordered within one partition.

### Consumer groups

```text
ledger-service
reconciliation-service
```

### Producer rules

- Core service does not send important events directly from business code.
- Business transaction inserts an outbox row.
- Outbox publisher sends the event to Kafka after commit.
- If Kafka is down, the outbox row remains pending.
- Outbox publisher retries later.

### Consumer rules

- Before processing event, check `processed_events`.
- If event ID already exists, skip.
- Process event and insert processed event in the same DB transaction.
- If processing fails, retry.
- After max retry attempts, send to DLT.

---

## 13. Core service package structure

Use this:

```text
core-api-service/
└── src/main/java/com/yourname/finpay/core/
    ├── CoreApiApplication.java
    ├── config/
    │   ├── SecurityConfig.java
    │   ├── JwtConfig.java
    │   ├── KafkaProducerConfig.java
    │   ├── RedisConfig.java
    │   ├── OpenApiConfig.java
    │   ├── JacksonConfig.java
    │   └── ClockConfig.java
    ├── common/
    │   ├── Money.java
    │   ├── ApiError.java
    │   ├── ErrorCode.java
    │   ├── GlobalExceptionHandler.java
    │   ├── CorrelationIdFilter.java
    │   └── RequestContext.java
    ├── identity/
    │   ├── api/
    │   │   ├── AuthController.java
    │   │   ├── RegisterRequest.java
    │   │   ├── LoginRequest.java
    │   │   ├── AuthResponse.java
    │   │   └── RefreshTokenRequest.java
    │   ├── domain/
    │   │   ├── UserEntity.java
    │   │   ├── RefreshTokenEntity.java
    │   │   └── UserRole.java
    │   ├── repo/
    │   │   ├── UserRepository.java
    │   │   └── RefreshTokenRepository.java
    │   └── service/
    │       ├── AuthService.java
    │       ├── JwtService.java
    │       └── PasswordPolicy.java
    ├── account/
    │   ├── api/
    │   │   ├── AccountController.java
    │   │   ├── CreateAccountRequest.java
    │   │   ├── AccountResponse.java
    │   │   └── DepositRequest.java
    │   ├── domain/
    │   │   ├── AccountEntity.java
    │   │   ├── AccountStatus.java
    │   │   └── AccountType.java
    │   ├── repo/
    │   │   └── AccountRepository.java
    │   └── service/
    │       ├── AccountService.java
    │       ├── AccountBalanceService.java
    │       └── AccountMapper.java
    ├── payment/
    │   ├── api/
    │   │   ├── PaymentController.java
    │   │   ├── CreatePaymentRequest.java
    │   │   └── PaymentResponse.java
    │   ├── domain/
    │   │   ├── PaymentEntity.java
    │   │   └── PaymentStatus.java
    │   ├── repo/
    │   │   └── PaymentRepository.java
    │   └── service/
    │       ├── PaymentService.java
    │       ├── PaymentValidator.java
    │       └── PaymentMapper.java
    ├── payout/
    │   ├── api/
    │   │   ├── PayoutController.java
    │   │   ├── CreatePayoutRequest.java
    │   │   └── PayoutResponse.java
    │   ├── domain/
    │   │   ├── PayoutEntity.java
    │   │   └── PayoutStatus.java
    │   ├── external/
    │   │   ├── ExternalPayoutClient.java
    │   │   ├── ProviderPayoutRequest.java
    │   │   └── ProviderPayoutResponse.java
    │   ├── repo/
    │   │   └── PayoutRepository.java
    │   └── service/
    │       ├── PayoutService.java
    │       └── PayoutMapper.java
    ├── idempotency/
    │   ├── IdempotencyKeyEntity.java
    │   ├── IdempotencyKeyRepository.java
    │   ├── IdempotencyService.java
    │   ├── IdempotencyRequestHasher.java
    │   └── DuplicateRequestException.java
    └── outbox/
        ├── OutboxEventEntity.java
        ├── OutboxEventRepository.java
        ├── OutboxEventFactory.java
        ├── OutboxPublisher.java
        └── OutboxStatus.java
```

---

## 14. Core database model

Use Flyway migrations.

### Migration files

```text
core-api-service/src/main/resources/db/migration/
├── V1__create_identity_tables.sql
├── V2__create_account_tables.sql
├── V3__create_payment_tables.sql
├── V4__create_payout_tables.sql
├── V5__create_idempotency_tables.sql
├── V6__create_outbox_tables.sql
└── V7__create_indexes.sql
```

### `users`

```sql
CREATE TABLE users (
    id UUID PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
```

### `refresh_tokens`

```sql
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);
```

### `accounts`

```sql
CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    account_number VARCHAR(40) NOT NULL UNIQUE,
    currency CHAR(3) NOT NULL,
    balance NUMERIC(19, 2) NOT NULL,
    available_balance NUMERIC(19, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    account_type VARCHAR(30) NOT NULL,
    version BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
```

Important:

- Use `@Version` on `version`.
- Also use pessimistic locking when mutating balances.

Repository method:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select a from AccountEntity a where a.id = :id")
Optional<AccountEntity> findByIdForUpdate(UUID id);
```

### `payments`

```sql
CREATE TABLE payments (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    source_account_id UUID NOT NULL REFERENCES accounts(id),
    destination_account_id UUID NOT NULL REFERENCES accounts(id),
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(30) NOT NULL,
    failure_code VARCHAR(80),
    failure_reason TEXT,
    idempotency_key VARCHAR(255) NOT NULL,
    correlation_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    failed_at TIMESTAMPTZ
);
```

Unique constraint:

```sql
CREATE UNIQUE INDEX uk_payments_user_idempotency
ON payments(user_id, idempotency_key);
```

### `payouts`

```sql
CREATE TABLE payouts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    source_account_id UUID NOT NULL REFERENCES accounts(id),
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL,
    external_bank_account_masked VARCHAR(80) NOT NULL,
    provider_reference VARCHAR(120),
    status VARCHAR(30) NOT NULL,
    failure_code VARCHAR(80),
    failure_reason TEXT,
    idempotency_key VARCHAR(255) NOT NULL,
    correlation_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    failed_at TIMESTAMPTZ
);
```

### `idempotency_keys`

```sql
CREATE TABLE idempotency_keys (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL,
    request_hash VARCHAR(128) NOT NULL,
    response_body JSONB,
    http_status INT,
    locked_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    UNIQUE(user_id, idempotency_key)
);
```

### `outbox_events`

```sql
CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(80) NOT NULL,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    message_key VARCHAR(120) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(30) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL
);
```

Indexes:

```sql
CREATE INDEX idx_outbox_status_next_attempt
ON outbox_events(status, next_attempt_at);

CREATE INDEX idx_payments_source_account_created
ON payments(source_account_id, created_at);

CREATE INDEX idx_payments_status_created
ON payments(status, created_at);

CREATE INDEX idx_payouts_status_created
ON payouts(status, created_at);
```

---

## 15. Ledger service structure

```text
ledger-service/
└── src/main/java/com/yourname/finpay/ledger/
    ├── LedgerApplication.java
    ├── config/
    │   ├── KafkaConsumerConfig.java
    │   ├── OpenApiConfig.java
    │   └── JacksonConfig.java
    ├── common/
    │   ├── GlobalExceptionHandler.java
    │   └── CorrelationIdLogging.java
    ├── consumer/
    │   ├── PaymentEventConsumer.java
    │   ├── PayoutEventConsumer.java
    │   └── ReconciliationEventConsumer.java
    ├── domain/
    │   ├── LedgerEntryEntity.java
    │   ├── AuditEventEntity.java
    │   ├── ProcessedEventEntity.java
    │   ├── LedgerEntryType.java
    │   └── LedgerDirection.java
    ├── repo/
    │   ├── LedgerEntryRepository.java
    │   ├── AuditEventRepository.java
    │   └── ProcessedEventRepository.java
    ├── service/
    │   ├── LedgerService.java
    │   ├── AuditService.java
    │   └── ConsumerIdempotencyService.java
    └── api/
        ├── LedgerQueryController.java
        ├── AuditQueryController.java
        └── LedgerEntryResponse.java
```

### Ledger DB migrations

```text
ledger-service/src/main/resources/db/migration/
├── V1__create_ledger_tables.sql
└── V2__create_indexes.sql
```

### `ledger_entries`

```sql
CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY,
    account_id UUID,
    transaction_id UUID NOT NULL,
    transaction_type VARCHAR(50) NOT NULL,
    direction VARCHAR(20) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL,
    description TEXT,
    event_id UUID NOT NULL,
    correlation_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
```

### `audit_events`

```sql
CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    aggregate_id UUID,
    aggregate_type VARCHAR(80),
    correlation_id UUID NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
```

### `processed_events`

```sql
CREATE TABLE processed_events (
    event_id UUID PRIMARY KEY,
    consumer_name VARCHAR(120) NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);
```

Important:

- `event_id` primary key prevents duplicate processing.
- Every Kafka consumer must use this.

---

## 16. Reconciliation service structure

```text
reconciliation-service/
└── src/main/java/com/yourname/finpay/recon/
    ├── ReconciliationApplication.java
    ├── config/
    │   ├── KafkaProducerConfig.java
    │   ├── OpenApiConfig.java
    │   └── JacksonConfig.java
    ├── settlement/
    │   ├── SettlementImportController.java
    │   ├── SettlementImportService.java
    │   ├── SettlementCsvParser.java
    │   ├── SettlementRecordEntity.java
    │   ├── SettlementRecordRepository.java
    │   └── SettlementRecordStatus.java
    ├── reconciliation/
    │   ├── ReconciliationController.java
    │   ├── ReconciliationService.java
    │   ├── ReconciliationRunEntity.java
    │   ├── ReconciliationMismatchEntity.java
    │   ├── ReconciliationRunRepository.java
    │   ├── ReconciliationMismatchRepository.java
    │   ├── MismatchType.java
    │   └── MismatchDetector.java
    ├── client/
    │   └── CorePaymentClient.java
    └── outbox/
        ├── OutboxEventEntity.java
        ├── OutboxEventRepository.java
        └── OutboxPublisher.java
```

### Reconciliation DB migrations

```text
reconciliation-service/src/main/resources/db/migration/
├── V1__create_settlement_tables.sql
├── V2__create_reconciliation_tables.sql
├── V3__create_outbox_tables.sql
└── V4__create_indexes.sql
```

### `settlement_records`

```sql
CREATE TABLE settlement_records (
    id UUID PRIMARY KEY,
    external_reference VARCHAR(120) NOT NULL,
    internal_transaction_id UUID,
    transaction_type VARCHAR(30) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(30) NOT NULL,
    settled_at TIMESTAMPTZ NOT NULL,
    raw_line TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
```

### `reconciliation_runs`

```sql
CREATE TABLE reconciliation_runs (
    id UUID PRIMARY KEY,
    started_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL,
    total_records INT NOT NULL DEFAULT 0,
    mismatch_count INT NOT NULL DEFAULT 0
);
```

### `reconciliation_mismatches`

```sql
CREATE TABLE reconciliation_mismatches (
    id UUID PRIMARY KEY,
    reconciliation_run_id UUID NOT NULL REFERENCES reconciliation_runs(id),
    mismatch_type VARCHAR(80) NOT NULL,
    internal_transaction_id UUID,
    external_reference VARCHAR(120),
    internal_amount NUMERIC(19, 2),
    external_amount NUMERIC(19, 2),
    currency CHAR(3),
    details TEXT,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);
```

---

## 17. API design

Use `/api/v1`.

### Auth APIs

#### Register

```http
POST /api/v1/auth/register
Content-Type: application/json
```

Request:

```json
{
  "fullName": "Ahmed Hassan",
  "email": "ahmed@example.com",
  "password": "StrongPassword123!"
}
```

Response:

```json
{
  "userId": "uuid",
  "email": "ahmed@example.com"
}
```

#### Login

```http
POST /api/v1/auth/login
Content-Type: application/json
```

Request:

```json
{
  "email": "ahmed@example.com",
  "password": "StrongPassword123!"
}
```

Response:

```json
{
  "accessToken": "jwt",
  "refreshToken": "opaque-refresh-token",
  "expiresInSeconds": 900
}
```

### Account APIs

#### Create account

```http
POST /api/v1/accounts
Authorization: Bearer <token>
Content-Type: application/json
```

Request:

```json
{
  "currency": "EUR",
  "accountType": "WALLET"
}
```

Response:

```json
{
  "accountId": "uuid",
  "accountNumber": "FP-2026-000001",
  "currency": "EUR",
  "balance": "0.00",
  "availableBalance": "0.00",
  "status": "ACTIVE"
}
```

#### Deposit

For MVP, protect this as admin-only or expose only under a `dev` profile.

```http
POST /api/v1/accounts/{accountId}/deposit
Authorization: Bearer <admin-token>
Content-Type: application/json
```

Request:

```json
{
  "amount": "1000.00",
  "currency": "EUR",
  "description": "Initial funding"
}
```

### Payment APIs

#### Create payment

```http
POST /api/v1/payments
Authorization: Bearer <token>
Idempotency-Key: 7cdb8a1f-35b1-4f1d-9ad3-1d328e447db1
Content-Type: application/json
```

Request:

```json
{
  "sourceAccountId": "uuid",
  "destinationAccountId": "uuid",
  "amount": "100.00",
  "currency": "EUR",
  "description": "Transfer to savings"
}
```

Response:

```json
{
  "paymentId": "uuid",
  "status": "COMPLETED",
  "sourceAccountId": "uuid",
  "destinationAccountId": "uuid",
  "amount": "100.00",
  "currency": "EUR",
  "createdAt": "2026-06-06T10:00:00Z",
  "completedAt": "2026-06-06T10:00:01Z"
}
```

For MVP, the payment can complete synchronously inside one database transaction because both accounts are inside `core-api-service`.

Still publish Kafka events asynchronously through the outbox.

This is the practical compromise:
- transactionally safe;
- easier to finish;
- still event-driven for downstream ledger/reconciliation/audit.

#### Get payment

```http
GET /api/v1/payments/{paymentId}
Authorization: Bearer <token>
```

#### Search payments

```http
GET /api/v1/payments?accountId=<uuid>&status=COMPLETED&from=2026-06-01&to=2026-06-06
Authorization: Bearer <token>
```

### Payout APIs

#### Create payout

```http
POST /api/v1/payouts
Authorization: Bearer <token>
Idempotency-Key: 741277f7-f875-4cdb-b761-ec63b47aeccb
Content-Type: application/json
```

Request:

```json
{
  "sourceAccountId": "uuid",
  "amount": "250.00",
  "currency": "EUR",
  "externalBankAccount": "DE89370400440532013000"
}
```

Response:

```json
{
  "payoutId": "uuid",
  "status": "COMPLETED",
  "providerReference": "BANK-REF-123456"
}
```

### Ledger APIs

#### Get account ledger

```http
GET /api/v1/ledger/accounts/{accountId}/entries
Authorization: Bearer <token>
```

Response:

```json
[
  {
    "entryId": "uuid",
    "transactionId": "uuid",
    "transactionType": "PAYMENT",
    "direction": "DEBIT",
    "amount": "100.00",
    "currency": "EUR",
    "createdAt": "2026-06-06T10:00:01Z"
  }
]
```

### Reconciliation APIs

#### Import settlement CSV

```http
POST /api/v1/settlements/import
Authorization: Bearer <admin-token>
Content-Type: multipart/form-data
```

CSV format:

```csv
external_reference,internal_transaction_id,transaction_type,amount,currency,status,settled_at
EXT-001,4f6c5b15-f4e1-4e1a-a9f4-e4f991d331f1,PAYMENT,100.00,EUR,COMPLETED,2026-06-06T10:05:00Z
EXT-002,0f4622a4-cd1d-4d3a-b416-23bc3bb9fd80,PAYOUT,250.00,EUR,COMPLETED,2026-06-06T10:06:00Z
```

#### Start reconciliation run

```http
POST /api/v1/reconciliation/runs
Authorization: Bearer <admin-token>
Content-Type: application/json
```

Request:

```json
{
  "from": "2026-06-01T00:00:00Z",
  "to": "2026-06-06T23:59:59Z"
}
```

Response:

```json
{
  "runId": "uuid",
  "status": "COMPLETED",
  "totalRecords": 100,
  "mismatchCount": 3
}
```

#### Get mismatches

```http
GET /api/v1/reconciliation/mismatches?runId=<uuid>
Authorization: Bearer <admin-token>
```

---

## 18. Payment flow

### Successful payment

```text
1. Client sends POST /payments with Idempotency-Key.
2. Core validates JWT.
3. Core checks idempotency key.
4. Core loads source account with PESSIMISTIC_WRITE lock.
5. Core loads destination account with PESSIMISTIC_WRITE lock.
6. Core validates balance and status.
7. Core debits source account.
8. Core credits destination account.
9. Core creates payment row with COMPLETED status.
10. Core inserts payment.created.v1 into outbox.
11. Core inserts payment.completed.v1 into outbox.
12. DB transaction commits.
13. OutboxPublisher sends events to Kafka.
14. Ledger service consumes events.
15. Ledger service creates debit/credit ledger entries.
16. Ledger service records processed event IDs.
17. Prometheus counters update.
```

### Failed payment: insufficient funds

```text
1. Client sends POST /payments.
2. Core validates idempotency key.
3. Core locks source account.
4. Core detects insufficient funds.
5. Core creates payment row with FAILED status.
6. Core inserts payment.failed.v1 into outbox.
7. Transaction commits.
8. OutboxPublisher sends event.
9. Ledger service stores audit event but no debit/credit entry.
```

### Duplicate payment request

```text
1. Client sends same POST /payments with same Idempotency-Key and same body.
2. Core finds existing idempotency record.
3. Core returns original response.
4. No new payment row.
5. No new account balance mutation.
6. No new Kafka event.
```

### Idempotency conflict

```text
1. Client sends same Idempotency-Key with different request body.
2. Core compares request hash.
3. Core returns HTTP 409 Conflict.
4. No payment is created.
```

---

## 19. Payout flow

```text
1. Client sends POST /payouts with Idempotency-Key.
2. Core validates source account.
3. Core locks source account.
4. Core deducts/reserves payout amount.
5. Core creates payout row with REQUESTED status.
6. Core calls simulated external provider.
7. If provider succeeds:
   - update payout to COMPLETED;
   - store provider reference;
   - insert payout.completed.v1 into outbox.
8. If provider fails after retries:
   - update payout to FAILED;
   - return funds or keep as failed based on your chosen rule;
   - insert payout.failed.v1 into outbox.
9. OutboxPublisher sends event.
10. Ledger service consumes event.
```

For MVP, use a simple fake provider class that randomly fails under a `dev` profile.

For stronger signal, use WireMock later.

---

## 20. Reconciliation flow

```text
1. Admin imports settlement CSV.
2. Reconciliation service validates rows.
3. Rows are stored in settlement_records.
4. Admin starts reconciliation run.
5. Service loads settlement records for date range.
6. Service calls core-api-service internal endpoint to fetch completed payments/payouts for date range.
7. Service compares:
   - external reference;
   - internal transaction ID;
   - amount;
   - currency;
   - status.
8. Mismatches are stored.
9. For each mismatch, reconciliation.mismatch.v1 is inserted into outbox.
10. OutboxPublisher sends mismatch events to Kafka.
11. Ledger service stores audit events.
12. Grafana dashboard shows mismatch count.
```

Internal endpoint in core:

```http
GET /internal/api/v1/transactions/settlement-candidates?from=...&to=...
```

Protect internal endpoint with a static internal API key for MVP.

---

## 21. Idempotency implementation

### Required behavior

For payment and payout creation:

- request must include `Idempotency-Key`;
- key length should be limited, example 20–255 chars;
- store hash of request body;
- store final response body;
- on repeat, return same response.

### Algorithm

```text
1. Receive request.
2. Extract authenticated user ID.
3. Extract Idempotency-Key header.
4. Hash normalized request body using SHA-256.
5. Try insert idempotency row:
   - user_id;
   - idempotency_key;
   - request_hash;
   - locked_until;
   - expires_at.
6. If insert succeeds:
   - process business operation;
   - store response_body and http_status;
   - return response.
7. If insert fails due to unique constraint:
   - load existing row.
   - if request_hash differs: return 409.
   - if response exists: return stored response.
   - if request is still locked: return 409 or 425.
```

### Classes

```text
IdempotencyService
IdempotencyRequestHasher
IdempotencyKeyEntity
IdempotencyKeyRepository
IdempotencyConflictException
IdempotencyInProgressException
```

### Important

Do not implement idempotency only in Redis. Redis is fine for lock speed, but PostgreSQL must store the final result.

---

## 22. Transactional outbox implementation

### Why it matters

Without outbox:

```text
DB commit succeeds.
Kafka publish fails.
System loses the event.
Ledger never sees the transaction.
```

With outbox:

```text
DB transaction writes business data + outbox row.
If Kafka is down, outbox row remains pending.
Publisher retries later.
```

### Outbox statuses

```text
NEW
PUBLISHED
FAILED
```

### Outbox publisher algorithm

```text
Every 2 seconds:
1. Select up to 50 outbox rows where:
   - status in NEW/FAILED;
   - next_attempt_at <= now.
2. Lock rows using FOR UPDATE SKIP LOCKED.
3. Send each event to Kafka.
4. If send succeeds:
   - status = PUBLISHED
   - published_at = now
5. If send fails:
   - attempts += 1
   - status = FAILED
   - next_attempt_at = now + backoff
   - last_error = exception message
```

Repository query:

```sql
SELECT *
FROM outbox_events
WHERE status IN ('NEW', 'FAILED')
  AND next_attempt_at <= now()
ORDER BY created_at
LIMIT 50
FOR UPDATE SKIP LOCKED;
```

### Classes

```text
OutboxEventEntity
OutboxEventRepository
OutboxEventFactory
OutboxPublisher
OutboxStatus
```

### Metrics

Expose:

```text
outbox.pending.count
outbox.publish.success.total
outbox.publish.failure.total
```

---

## 23. Consumer idempotency

Each Kafka consumer must be safe against duplicate events.

Algorithm:

```text
1. Receive event.
2. Start DB transaction.
3. Try insert event_id into processed_events.
4. If insert fails:
   - event was already processed;
   - skip.
5. Process event.
6. Commit transaction.
```

Classes:

```text
ConsumerIdempotencyService
ProcessedEventEntity
ProcessedEventRepository
```

---

## 24. Error handling

### API error format

Return consistent errors:

```json
{
  "timestamp": "2026-06-06T10:00:00Z",
  "status": 400,
  "errorCode": "INSUFFICIENT_FUNDS",
  "message": "Source account has insufficient available balance",
  "correlationId": "uuid"
}
```

### Error codes

Use enum:

```text
VALIDATION_ERROR
UNAUTHORIZED
FORBIDDEN
ACCOUNT_NOT_FOUND
ACCOUNT_NOT_ACTIVE
INSUFFICIENT_FUNDS
IDEMPOTENCY_KEY_MISSING
IDEMPOTENCY_CONFLICT
PAYMENT_NOT_FOUND
PAYOUT_PROVIDER_FAILED
RECONCILIATION_FILE_INVALID
INTERNAL_ERROR
```

### Classes

```text
GlobalExceptionHandler
ApiError
ErrorCode
BusinessException
NotFoundException
ForbiddenOperationException
```

---

## 25. Security design

### MVP security

- JWT access token, 15-minute expiry.
- Refresh token, 7-day expiry.
- BCrypt password hashing.
- Roles:
  - `CUSTOMER`
  - `ADMIN`
- Secure all APIs except:
  - `/api/v1/auth/register`
  - `/api/v1/auth/login`
  - `/actuator/health`
  - `/swagger-ui/**`
  - `/v3/api-docs/**` in local only.

### Do not overbuild

Do not implement OAuth2 login, Keycloak, or complex permission systems in MVP.

### Security classes

```text
SecurityConfig
JwtService
JwtAuthenticationFilter
CurrentUser
CurrentUserArgumentResolver
PasswordPolicy
```

### Rules

- A customer can only access their own accounts/payments/payouts.
- Admin can view reconciliation and seed deposits.
- Internal service endpoints require an internal API key.

---

## 26. Docker Compose

Use Docker Compose for local development.

Start with infrastructure only, then add services.

### `.env.example`

```env
POSTGRES_USER=finpay
POSTGRES_PASSWORD=finpay
POSTGRES_DB=finpay

JWT_SECRET=change-me-to-a-long-random-secret
INTERNAL_API_KEY=change-me-internal-key

CORE_DB_URL=jdbc:postgresql://postgres:5432/core_db
LEDGER_DB_URL=jdbc:postgresql://postgres:5432/ledger_db
RECON_DB_URL=jdbc:postgresql://postgres:5432/recon_db

KAFKA_BOOTSTRAP_SERVERS=kafka:29092
REDIS_HOST=redis
REDIS_PORT=6379
```

### `docker-compose.yml`

Use this as your starting point:

```yaml
services:
  postgres:
    image: postgres:16
    container_name: finpay-postgres
    environment:
      POSTGRES_USER: finpay
      POSTGRES_PASSWORD: finpay
      POSTGRES_DB: postgres
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./infra/postgres/init-databases.sql:/docker-entrypoint-initdb.d/init-databases.sql
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U finpay"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7
    container_name: finpay-redis
    ports:
      - "6379:6379"

  kafka:
    image: confluentinc/cp-kafka:7.8.0
    container_name: finpay-kafka
    ports:
      - "9092:9092"
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka:9093
      KAFKA_LISTENERS: PLAINTEXT://kafka:29092,PLAINTEXT_HOST://0.0.0.0:9092,CONTROLLER://kafka:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT,CONTROLLER:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
      CLUSTER_ID: MkU3OEVBNTcwNTJENDM2Qk
    healthcheck:
      test: ["CMD", "kafka-topics", "--bootstrap-server", "localhost:9092", "--list"]
      interval: 10s
      timeout: 10s
      retries: 10

  kafka-ui:
    image: provectuslabs/kafka-ui:latest
    container_name: finpay-kafka-ui
    ports:
      - "8089:8080"
    environment:
      KAFKA_CLUSTERS_0_NAME: finpay-local
      KAFKA_CLUSTERS_0_BOOTSTRAPSERVERS: kafka:29092
    depends_on:
      kafka:
        condition: service_healthy

  prometheus:
    image: prom/prometheus:latest
    container_name: finpay-prometheus
    ports:
      - "9090:9090"
    volumes:
      - ./infra/prometheus/prometheus.yml:/etc/prometheus/prometheus.yml
    depends_on:
      - core-api-service
      - ledger-service
      - reconciliation-service

  grafana:
    image: grafana/grafana:latest
    container_name: finpay-grafana
    ports:
      - "3000:3000"
    volumes:
      - grafana_data:/var/lib/grafana
      - ./infra/grafana/provisioning:/etc/grafana/provisioning
      - ./infra/grafana/dashboards:/var/lib/grafana/dashboards
    depends_on:
      - prometheus

  core-api-service:
    build:
      context: .
      dockerfile: core-api-service/Dockerfile
    container_name: finpay-core-api
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/core_db
      SPRING_DATASOURCE_USERNAME: finpay
      SPRING_DATASOURCE_PASSWORD: finpay
      SPRING_KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      SPRING_DATA_REDIS_HOST: redis
      JWT_SECRET: ${JWT_SECRET}
      INTERNAL_API_KEY: ${INTERNAL_API_KEY}
    depends_on:
      postgres:
        condition: service_healthy
      kafka:
        condition: service_healthy
      redis:
        condition: service_started

  ledger-service:
    build:
      context: .
      dockerfile: ledger-service/Dockerfile
    container_name: finpay-ledger
    ports:
      - "8081:8081"
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/ledger_db
      SPRING_DATASOURCE_USERNAME: finpay
      SPRING_DATASOURCE_PASSWORD: finpay
      SPRING_KAFKA_BOOTSTRAP_SERVERS: kafka:29092
    depends_on:
      postgres:
        condition: service_healthy
      kafka:
        condition: service_healthy

  reconciliation-service:
    build:
      context: .
      dockerfile: reconciliation-service/Dockerfile
    container_name: finpay-reconciliation
    ports:
      - "8082:8082"
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/recon_db
      SPRING_DATASOURCE_USERNAME: finpay
      SPRING_DATASOURCE_PASSWORD: finpay
      SPRING_KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      CORE_API_BASE_URL: http://core-api-service:8080
      INTERNAL_API_KEY: ${INTERNAL_API_KEY}
    depends_on:
      postgres:
        condition: service_healthy
      kafka:
        condition: service_healthy
      core-api-service:
        condition: service_started

volumes:
  postgres_data:
  grafana_data:
```

### Create multiple PostgreSQL databases

Create:

```text
infra/postgres/init-databases.sql
```

Content:

```sql
CREATE DATABASE core_db;
CREATE DATABASE ledger_db;
CREATE DATABASE recon_db;

GRANT ALL PRIVILEGES ON DATABASE core_db TO finpay;
GRANT ALL PRIVILEGES ON DATABASE ledger_db TO finpay;
GRANT ALL PRIVILEGES ON DATABASE recon_db TO finpay;
```

### Local commands

Start infra/services:

```bash
docker compose up -d --build
```

Check logs:

```bash
docker compose logs -f core-api-service
docker compose logs -f ledger-service
docker compose logs -f reconciliation-service
```

Stop:

```bash
docker compose down
```

Delete volumes:

```bash
docker compose down -v
```

---

## 27. Dockerfiles

Each service should have a Dockerfile.

Example for `core-api-service/Dockerfile`:

```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY common-events/pom.xml common-events/pom.xml
COPY core-api-service/pom.xml core-api-service/pom.xml
COPY common-events common-events
COPY core-api-service core-api-service
RUN ./mvnw -pl core-api-service -am -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/core-api-service/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Better alternative:

Build JARs in GitHub Actions/local Maven, then Dockerfile only copies the JAR. This is faster and simpler.

Example:

```dockerfile
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Use the simpler version first.

---

## 28. Spring configuration

### `core-api-service/src/main/resources/application.yml`

```yaml
server:
  port: 8080

spring:
  application:
    name: core-api-service

  datasource:
    url: jdbc:postgresql://localhost:5432/core_db
    username: finpay
    password: finpay

  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
    properties:
      hibernate:
        jdbc:
          time_zone: UTC

  flyway:
    enabled: true

  kafka:
    bootstrap-servers: localhost:9092
    producer:
      properties:
        enable.idempotence: true
        acks: all
        retries: 10
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer

  data:
    redis:
      host: localhost
      port: 6379

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus,metrics
  endpoint:
    health:
      probes:
        enabled: true

app:
  jwt:
    secret: ${JWT_SECRET:dev-secret-change-me}
    access-token-minutes: 15
    refresh-token-days: 7
  internal-api-key: ${INTERNAL_API_KEY:dev-internal-key}
  outbox:
    batch-size: 50
    fixed-delay-ms: 2000
```

### Docker profile

`application-docker.yml`:

```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL}
    username: ${SPRING_DATASOURCE_USERNAME}
    password: ${SPRING_DATASOURCE_PASSWORD}

  kafka:
    bootstrap-servers: ${SPRING_KAFKA_BOOTSTRAP_SERVERS}

  data:
    redis:
      host: ${SPRING_DATA_REDIS_HOST}
      port: 6379
```

Repeat similar configs for `ledger-service` and `reconciliation-service`.

---

## 29. Implementation order

Follow this order exactly.

### Milestone 0: Repo setup

Goal: project compiles.

Tasks:

1. Create GitHub repo.
2. Create root Maven project.
3. Create modules:
   - `common-events`
   - `core-api-service`
   - `ledger-service`
   - `reconciliation-service`
4. Add basic Spring Boot apps.
5. Add `.gitignore`.
6. Add `README.md`.
7. Add Docker Compose infra: PostgreSQL, Redis, Kafka, Kafka UI.
8. Add GitHub Actions basic Maven build.

Done when:

```bash
mvn clean test
docker compose up -d postgres redis kafka kafka-ui
```

works.

Suggested commit:

```bash
git commit -m "chore: initialize multi-module fintech platform"
```

---

### Milestone 1: Core service identity/auth

Goal: register and login work.

Tasks:

1. Create `users` and `refresh_tokens` migrations.
2. Create `UserEntity`.
3. Create `UserRepository`.
4. Create `AuthController`.
5. Create `AuthService`.
6. Create password hashing using BCrypt.
7. Create JWT generation.
8. Configure Spring Security.
9. Add register/login tests.

Done when:

- user can register;
- user can login;
- protected endpoint rejects missing token;
- protected endpoint accepts valid token.

Suggested commit:

```bash
git commit -m "feat(core): add user registration and JWT login"
```

---

### Milestone 2: Accounts and deposits

Goal: user can create account and admin/dev can deposit.

Tasks:

1. Create account migration.
2. Create `AccountEntity`.
3. Add `@Version`.
4. Add `AccountRepository`.
5. Add `findByIdForUpdate`.
6. Add account creation API.
7. Add deposit API.
8. Add validation.
9. Add tests.

Done when:

- create account returns account ID;
- deposit increases balance;
- invalid negative deposit fails;
- customer cannot access another customer’s account.

Suggested commit:

```bash
git commit -m "feat(core): add accounts and deposits"
```

---

### Milestone 3: Idempotency module

Goal: duplicate payment/payout requests cannot create duplicates.

Tasks:

1. Create `idempotency_keys` migration.
2. Create `IdempotencyKeyEntity`.
3. Create `IdempotencyService`.
4. Create request body hasher.
5. Add utility method:
   ```java
   executeIdempotently(userId, key, requestBody, operation)
   ```
6. Add tests:
   - same key same body returns same response;
   - same key different body returns 409;
   - missing key returns 400.

Done when idempotency is ready before payment implementation.

Suggested commit:

```bash
git commit -m "feat(core): add persistent idempotency keys"
```

---

### Milestone 4: Payment flow

Goal: internal account-to-account transfer works safely.

Tasks:

1. Create `payments` migration.
2. Create `PaymentEntity`.
3. Create `PaymentRepository`.
4. Create `PaymentController`.
5. Create `PaymentService`.
6. In `PaymentService.createPayment()`:
   - validate idempotency;
   - lock source account;
   - lock destination account;
   - validate balances;
   - debit source;
   - credit destination;
   - create completed/failed payment row.
7. Add tests:
   - successful transfer;
   - insufficient funds;
   - same source/destination rejected;
   - duplicate idempotency key does not double debit;
   - concurrent payments do not overdraft.

Done when money cannot be corrupted under concurrent requests.

Suggested commit:

```bash
git commit -m "feat(core): add transactional internal payments"
```

---

### Milestone 5: Outbox and Kafka publishing

Goal: payment events are published reliably.

Tasks:

1. Create `outbox_events` migration.
2. Create `OutboxEventEntity`.
3. Create `OutboxEventFactory`.
4. Create `OutboxPublisher`.
5. Add payment events to outbox inside payment transaction:
   - `payment.created.v1`;
   - `payment.completed.v1`;
   - `payment.failed.v1`.
6. Add Kafka producer config.
7. Add local Kafka topic creation script.
8. Add integration test:
   - create payment;
   - outbox row created;
   - publisher sends event;
   - status becomes `PUBLISHED`.

Done when Kafka UI shows events.

Suggested commit:

```bash
git commit -m "feat(core): publish payment events through outbox"
```

---

### Milestone 6: Ledger service

Goal: ledger service consumes payment events and stores immutable ledger.

Tasks:

1. Create ledger DB migrations.
2. Create `LedgerEntryEntity`.
3. Create `AuditEventEntity`.
4. Create `ProcessedEventEntity`.
5. Create Kafka consumers:
   - `PaymentEventConsumer`;
   - later `PayoutEventConsumer`;
   - later `ReconciliationEventConsumer`.
6. Implement idempotent event handling.
7. For `payment.completed.v1`, create:
   - debit entry for source account;
   - credit entry for destination account.
8. For `payment.failed.v1`, create audit event only.
9. Add query API.
10. Add integration tests with Kafka + PostgreSQL Testcontainers.

Done when payment creates visible ledger entries.

Suggested commit:

```bash
git commit -m "feat(ledger): consume payment events and create ledger entries"
```

---

### Milestone 7: Payout flow

Goal: payout to simulated external provider works with retries.

Tasks:

1. Create `payouts` migration.
2. Create `PayoutEntity`.
3. Create payout API.
4. Create `ExternalPayoutClient`.
5. Add Resilience4j retry/circuit breaker.
6. Deduct money safely.
7. On success publish `payout.completed.v1`.
8. On failure publish `payout.failed.v1`.
9. Add ledger consumer handling.
10. Add tests:
    - successful payout;
    - provider failure;
    - duplicate payout idempotency;
    - retry behavior.

Done when payout lifecycle appears in Kafka and ledger.

Suggested commit:

```bash
git commit -m "feat(core): add payout flow with provider retry"
```

---

### Milestone 8: Reconciliation service

Goal: imported settlement file detects mismatches.

Tasks:

1. Create reconciliation DB migrations.
2. Create settlement CSV parser.
3. Create settlement import API.
4. Create internal core transaction candidate API.
5. Create `ReconciliationService`.
6. Implement mismatch detection:
   - missing internal transaction;
   - missing external settlement;
   - amount mismatch;
   - currency mismatch;
   - status mismatch.
7. Publish `reconciliation.mismatch.v1`.
8. Add ledger audit consumer.
9. Add tests with sample CSV files.

Done when mismatch records are visible via API and Kafka.

Suggested commit:

```bash
git commit -m "feat(recon): add settlement import and mismatch detection"
```

---

### Milestone 9: Retry and dead-letter topics

Goal: failed event consumption goes to DLT after retries.

Tasks:

1. Configure Kafka listener error handling.
2. Add retry policy.
3. Add DLT publishing.
4. Add malformed event test.
5. Add DLT metric.
6. Document how to inspect DLT in Kafka UI.

Done when bad event does not crash the service forever.

Suggested commit:

```bash
git commit -m "feat(kafka): add retry and dead-letter handling"
```

---

### Milestone 10: Observability

Goal: system is observable.

Tasks:

1. Add Actuator to all services.
2. Expose `/actuator/health`.
3. Expose `/actuator/prometheus`.
4. Add custom Micrometer counters.
5. Add Prometheus config.
6. Add Grafana dashboard.
7. Add alert examples.
8. Add correlation ID filter.

Done when Grafana shows:

- payment count;
- payout failures;
- reconciliation mismatches;
- outbox backlog;
- API latency;
- JVM memory.

Suggested commit:

```bash
git commit -m "feat(obs): add prometheus metrics and grafana dashboard"
```

---

### Milestone 11: Test hardening

Goal: project has recruiter-grade tests.

Minimum tests:

1. Unit tests:
   - `PaymentValidatorTest`
   - `PaymentServiceTest`
   - `IdempotencyServiceTest`
   - `MismatchDetectorTest`

2. Integration tests:
   - `PaymentFlowIntegrationTest`
   - `PaymentIdempotencyIntegrationTest`
   - `PaymentConcurrencyIntegrationTest`
   - `OutboxPublisherIntegrationTest`
   - `LedgerConsumerIntegrationTest`
   - `ReconciliationIntegrationTest`

3. API tests:
   - auth flow;
   - account flow;
   - payment flow;
   - reconciliation flow.

Done when:

```bash
mvn clean verify
```

passes.

Suggested commit:

```bash
git commit -m "test: add integration coverage for payment and reconciliation flows"
```

---

### Milestone 12: AWS deployment

Goal: project runs on AWS.

Use EC2 + Docker Compose first. It is enough for portfolio and cheaper than a fully managed Kafka setup.

Tasks:

1. Launch EC2 instance.
2. Install Docker.
3. Clone repo.
4. Create production `.env`.
5. Run Docker Compose.
6. Open only required ports.
7. Add Nginx reverse proxy.
8. Add GitHub Actions deploy step.
9. Add CloudWatch agent or Docker logs strategy.
10. Document architecture and cost warning.

Done when:

- Swagger is reachable from browser;
- health endpoint is reachable;
- Kafka/Postgres/Redis are not publicly exposed;
- README contains deployment steps and screenshots.

Suggested commit:

```bash
git commit -m "docs: add AWS EC2 deployment guide"
```

---

## 30. GitHub Actions CI

Create `.github/workflows/ci.yml`.

```yaml
name: CI

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  build-test:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up Java
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven

      - name: Build and test
        run: mvn clean verify
```

Later add:

- Docker image build;
- push to ECR;
- deploy to EC2/ECS.

---

## 31. AWS deployment plan

### Recommended portfolio deployment

Use:

```text
AWS EC2
Docker Compose
Nginx
GitHub Actions deploy over SSH
CloudWatch agent optional
```

Do not start with MSK. Managed Kafka can become expensive. For portfolio, running Kafka inside Docker Compose on EC2 is acceptable if you clearly say this is a demo deployment.

### EC2 instance recommendation

For local-like demo deployment, Kafka + PostgreSQL + three Spring services + Grafana is heavy.

Use at least:

```text
t3.medium or t3.large
30 GB EBS
Amazon Linux 2023
```

For cost control:

- shut it down when not demoing;
- do not keep Grafana/Prometheus public;
- use AWS billing alarms.

### Security group

Inbound:

```text
22   SSH    your IP only
80   HTTP   0.0.0.0/0
443  HTTPS  0.0.0.0/0
```

Optional temporary only:

```text
8080 Swagger/API from your IP only
3000 Grafana from your IP only
```

Never expose publicly:

```text
5432 PostgreSQL
6379 Redis
9092 Kafka
8089 Kafka UI
```

### EC2 setup commands

On Amazon Linux 2023:

```bash
sudo yum update -y
sudo yum install -y docker git
sudo service docker start
sudo usermod -a -G docker ec2-user
```

Reconnect SSH after adding user to docker group.

Install Docker Compose plugin if needed following Docker’s official instructions.

Clone repo:

```bash
git clone https://github.com/<your-user>/finpay-recon-platform.git
cd finpay-recon-platform
cp .env.example .env
nano .env
docker compose up -d --build
```

Check:

```bash
docker compose ps
docker compose logs -f core-api-service
```

### Nginx reverse proxy

Install Nginx:

```bash
sudo yum install -y nginx
sudo systemctl enable nginx
sudo systemctl start nginx
```

Example config:

```nginx
server {
    listen 80;
    server_name your-domain.com;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

For HTTPS, add Certbot later.

### Better AWS architecture later

After EC2 deployment works, document this as your “production-style target architecture”:

```text
GitHub Actions
   -> build Docker images
   -> push to Amazon ECR
   -> deploy to Amazon ECS Fargate

Runtime:
   ECS Fargate services:
      core-api-service
      ledger-service
      reconciliation-service

Managed dependencies:
   Amazon RDS PostgreSQL
   Amazon ElastiCache Redis
   Amazon MSK or Confluent Cloud Kafka
   Application Load Balancer
   CloudWatch Logs
   AWS Secrets Manager
```

This is a strong architecture diagram, but not required for MVP.

---

## 32. Prometheus config

Create:

```text
infra/prometheus/prometheus.yml
```

Content:

```yaml
global:
  scrape_interval: 15s

scrape_configs:
  - job_name: 'core-api-service'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['core-api-service:8080']

  - job_name: 'ledger-service'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['ledger-service:8081']

  - job_name: 'reconciliation-service'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['reconciliation-service:8082']
```

### Custom metrics to implement

In core:

```text
payments.created.total
payments.completed.total
payments.failed.total
payouts.completed.total
payouts.failed.total
outbox.pending.count
outbox.publish.failures.total
```

In ledger:

```text
ledger.events.consumed.total
ledger.events.duplicates.total
ledger.entries.created.total
```

In reconciliation:

```text
reconciliation.runs.total
reconciliation.mismatches.total
settlement.records.imported.total
```

### Grafana panels

Create panels for:

1. Payment success/failure count.
2. Payout failures.
3. Reconciliation mismatch count.
4. Outbox backlog.
5. HTTP request latency.
6. JVM memory.
7. Kafka consumer processing failures.
8. Error rate by service.

### Alert examples

```yaml
groups:
  - name: finpay-alerts
    rules:
      - alert: OutboxBacklogHigh
        expr: outbox_pending_count > 50
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "Outbox backlog is high"

      - alert: ReconciliationMismatchDetected
        expr: increase(reconciliation_mismatches_total[10m]) > 0
        for: 1m
        labels:
          severity: warning
        annotations:
          summary: "Reconciliation mismatch detected"
```

---

## 33. Testing strategy

### Unit tests

Focus on business logic:

```text
PaymentValidatorTest
PaymentServiceTest
AccountBalanceServiceTest
IdempotencyRequestHasherTest
IdempotencyServiceTest
MismatchDetectorTest
SettlementCsvParserTest
```

### Integration tests

Use Testcontainers.

Base containers:

```text
PostgreSQLContainer
KafkaContainer or ConfluentKafkaContainer
GenericContainer Redis
```

Tests:

#### `PaymentFlowIntegrationTest`

Covers:

- register;
- create two accounts;
- deposit;
- transfer;
- verify balances;
- verify payment status.

#### `PaymentIdempotencyIntegrationTest`

Covers:

- same idempotency key and same body returns same payment ID;
- same idempotency key and different body returns 409;
- balance is debited once.

#### `PaymentConcurrencyIntegrationTest`

Scenario:

- source balance = 100;
- fire two parallel payments of 80;
- only one succeeds;
- final balance cannot be negative.

#### `OutboxPublisherIntegrationTest`

Covers:

- payment creates outbox rows;
- publisher sends to Kafka;
- outbox status becomes published.

#### `LedgerConsumerIntegrationTest`

Covers:

- consume `payment.completed.v1`;
- create debit and credit ledger entries;
- duplicate event does not create duplicates.

#### `ReconciliationIntegrationTest`

Covers:

- import CSV;
- run reconciliation;
- amount mismatch is detected;
- mismatch event is published.

### Manual test script

After Docker Compose is running:

1. Register user A.
2. Register user B.
3. Login as admin/dev.
4. Create account for A.
5. Create account for B.
6. Deposit 1000 EUR into A.
7. Transfer 100 EUR from A to B.
8. Check payment status.
9. Check ledger entries.
10. Import settlement CSV with wrong amount.
11. Run reconciliation.
12. Check mismatch.
13. Check Kafka UI.
14. Check Grafana.

---

## 34. OpenAPI/Swagger

Add SpringDoc.

Local URLs:

```text
Core API: http://localhost:8080/swagger-ui.html
Ledger API: http://localhost:8081/swagger-ui.html
Recon API: http://localhost:8082/swagger-ui.html
```

Swagger must show:

- auth APIs;
- accounts APIs;
- payments APIs;
- payouts APIs;
- ledger APIs;
- reconciliation APIs.

Add examples in request/response annotations later.

---

## 35. README structure

Your README must not be generic.

Use this structure:

```text
# Event-Driven Payment & Reconciliation Platform

## Why this project exists
One paragraph.

## Architecture
Diagram.

## Tech stack
Bullets.

## Main features
Bullets.

## Local setup
Commands.

## API walkthrough
Step-by-step curl commands.

## Kafka topics
Table.

## Database design
Brief explanation.

## Reliability patterns
Idempotency, outbox, retries, DLT, idempotent consumers.

## Testing
How to run tests and what they cover.

## Observability
Prometheus/Grafana screenshots.

## AWS deployment
Architecture and link to docs/aws-deployment.md.

## What I would improve next
Short list.
```

Add screenshots:

- Swagger;
- Kafka UI topics;
- Grafana dashboard;
- reconciliation mismatch response;
- GitHub Actions passing;
- AWS running health endpoint.

---

## 36. CV bullets

Use one or two bullets only.

### Strong bullet

Built an event-driven payment and reconciliation platform using Java 21, Spring Boot 3, Kafka, PostgreSQL, Redis and Docker; implemented transactional account transfers, idempotency keys, outbox-based event publishing, retry/DLQ handling, immutable ledger/audit records, reconciliation mismatch detection, Prometheus/Grafana monitoring and Testcontainers integration tests.

### Shorter bullet

Developed a fintech payment backend with Spring Boot, Kafka and PostgreSQL, covering idempotent transfers, payout failure handling, audit ledger, settlement reconciliation, Dockerized local setup, CI and AWS EC2 deployment.

### Interview framing

Say this:

“I built it to simulate the parts of payment systems that usually fail in production: duplicate requests, partial failures between database and Kafka, consumer retries, external provider failures, and settlement mismatches.”

---

## 37. Interview talking points

Prepare answers to these.

### Why use an outbox?

Because committing the payment to PostgreSQL and publishing to Kafka are two separate systems. If the database commit succeeds but Kafka publish fails, downstream services never see the transaction. Outbox makes event publishing retryable and recoverable.

### How do you prevent duplicate payments?

Use a required `Idempotency-Key` per user and request body hash. Same key and same request returns the original response. Same key and different request returns 409. Account mutation happens once.

### How do you prevent negative balances?

Lock the source account row during balance mutation using pessimistic locking. Validate available balance inside the same transaction before debiting.

### Why not use `double` for money?

Floating-point arithmetic can introduce precision errors. Use `BigDecimal` with fixed scale.

### What happens if Kafka is down?

Business transaction still commits with an outbox row. Outbox publisher retries later. Event is not lost.

### What happens if a Kafka consumer receives the same event twice?

The consumer checks `processed_events` using `eventId`. Duplicate event is skipped.

### What is reconciliation?

Reconciliation compares internal transaction records against external settlement records from a bank/provider. It detects missing transactions, amount mismatches, currency mismatches, status mismatches, and duplicate references.

### Why EC2 instead of ECS/MSK for MVP?

EC2 + Docker Compose is cheaper and easier for a portfolio demo. The architecture can later be moved to ECS, RDS, ElastiCache and managed Kafka.

---

## 38. Common mistakes to avoid

Do not:

- build frontend first;
- add React before backend is strong;
- skip tests;
- skip README;
- use H2 for all tests;
- publish Kafka events directly inside controllers;
- use `double` for money;
- expose database/Kafka ports publicly on AWS;
- make every feature a separate microservice;
- add Kubernetes before AWS EC2 deployment works;
- claim production-grade without showing monitoring/tests/retry/idempotency.

---

## 39. Definition of finished

The project is finished when all of this is true:

- `docker compose up -d --build` starts everything.
- Swagger works.
- User can register/login.
- User can create accounts.
- Deposit works.
- Payment works.
- Duplicate payment does not double debit.
- Concurrent payments do not overdraw account.
- Payment events appear in Kafka.
- Ledger service creates entries.
- Payout success/failure works.
- Reconciliation detects mismatches.
- DLT handling is demonstrated.
- Prometheus scrapes all services.
- Grafana dashboard has useful panels.
- `mvn clean verify` passes.
- GitHub Actions is green.
- AWS EC2 deployment works.
- README explains the architecture clearly.
- CV bullet is honest and specific.

---

## 40. Suggested build timeline

Use this as execution order, not a fixed calendar.

### Phase 1: Foundation

- repo;
- Maven modules;
- Docker Compose;
- PostgreSQL/Kafka/Redis;
- GitHub Actions.

### Phase 2: Core banking

- auth;
- accounts;
- deposits;
- payments;
- idempotency;
- concurrency tests.

### Phase 3: Event-driven reliability

- outbox;
- Kafka publishing;
- ledger service;
- idempotent consumers;
- retry/DLT.

### Phase 4: Fintech depth

- payouts;
- external provider failure;
- reconciliation;
- mismatch events.

### Phase 5: Production polish

- observability;
- Dockerfiles;
- AWS EC2;
- README;
- screenshots;
- CV bullets;
- interview notes.

---

## 41. Minimum demo script for recruiters/interviewers

Record a 2–3 minute screen demo after finishing.

Script:

1. Show architecture diagram.
2. Run:
   ```bash
   docker compose ps
   ```
3. Open Swagger.
4. Create payment.
5. Repeat same payment with same idempotency key and show same response.
6. Show Kafka UI events.
7. Show ledger entries.
8. Import settlement CSV with wrong amount.
9. Run reconciliation.
10. Show mismatch result.
11. Show Grafana dashboard.
12. Show GitHub Actions green check.

This will make the project look real.

---

## 42. Official references checked

Use these when you need exact installation/configuration details:

- Spring Boot reference docs: https://docs.spring.io/spring-boot/reference/
- Spring Boot 3.5 stable docs: https://docs.spring.io/spring-boot/reference/index.html
- Docker Compose docs: https://docs.docker.com/compose/
- Testcontainers Java docs: https://java.testcontainers.org/
- Testcontainers Kafka module: https://java.testcontainers.org/modules/kafka/
- Spring Boot Testcontainers docs: https://docs.spring.io/spring-boot/reference/testing/testcontainers.html
- Spring Boot Actuator Prometheus endpoint: https://docs.spring.io/spring-boot/api/rest/actuator/prometheus.html
- GitHub Actions Java with Maven: https://docs.github.com/en/actions/tutorials/build-and-test-code/java-with-maven
- AWS ECS docs: https://docs.aws.amazon.com/AmazonECS/latest/developerguide/Welcome.html
- AWS ECR Docker push docs: https://docs.aws.amazon.com/AmazonECR/latest/userguide/docker-push-ecr-image.html
- AWS EC2 security groups: https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/ec2-security-groups.html
- AWS Docker on Amazon Linux guidance: https://docs.aws.amazon.com/serverless-application-model/latest/developerguide/install-docker.html
- AWS CloudWatch agent docs: https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/Install-CloudWatch-Agent.html

---

## 43. Final recommendation

Build the project in this exact order:

1. Docker + repo + CI.
2. Auth/accounts/deposit.
3. Payment with idempotency and locking.
4. Outbox + Kafka.
5. Ledger consumer.
6. Payout failure flow.
7. Reconciliation.
8. Retry/DLT.
9. Observability.
10. AWS EC2.
11. README/screenshots/CV polish.

The highest-value part is not “JWT login.” The highest-value part is this chain:

```text
Payment request
-> idempotency
-> transactional balance update
-> outbox
-> Kafka
-> idempotent ledger consumer
-> reconciliation mismatch detection
-> monitoring
-> AWS deployment
```

That is the part recruiters and interviewers will care about.
