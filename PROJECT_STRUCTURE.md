# FinPay Reconciliation Platform - Project Structure

This document shows the target structure of the finished project based on the
project blueprint. Files should be created incrementally during their relevant
milestones, not all at once.

The project uses the base package:

```text
org.fintech.finpay
```

## Complete Project Tree

```text
finpay-recon-platform/
├── README.md
├── pom.xml
├── docker-compose.yml
├── docker-compose.aws.yml
├── .env.example
├── .gitignore
│
├── .github/
│   └── workflows/
│       └── ci.yml
│
├── docs/
│   ├── architecture.md
│   ├── api-examples.md
│   ├── aws-deployment.md
│   ├── reconciliation-format.md
│   └── interview-notes.md
│
├── infra/
│   ├── postgres/
│   │   └── init-databases.sql
│   ├── kafka/
│   │   └── create-topics.sh
│   ├── prometheus/
│   │   ├── prometheus.yml
│   │   └── alerts.yml
│   ├── grafana/
│   │   ├── dashboards/
│   │   │   └── finpay-dashboard.json
│   │   └── provisioning/
│   │       ├── dashboards/
│   │       │   └── dashboards.yml
│   │       └── datasources/
│   │           └── prometheus.yml
│   └── aws/
│       ├── ec2-user-data.sh
│       └── nginx.conf
│
├── common-events/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   └── java/
│       │       └── org/fintech/finpay/events/
│       │           ├── EventEnvelope.java
│       │           ├── MoneyDto.java
│       │           ├── AuditEvent.java
│       │           ├── PaymentCreatedEvent.java
│       │           ├── PaymentCompletedEvent.java
│       │           ├── PaymentFailedEvent.java
│       │           ├── PayoutRequestedEvent.java
│       │           ├── PayoutCompletedEvent.java
│       │           ├── PayoutFailedEvent.java
│       │           └── ReconciliationMismatchEvent.java
│       └── test/
│           └── java/
│               └── org/fintech/finpay/events/
│
├── core-api-service/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   │   └── org/fintech/finpay/core/
│       │   │       ├── CoreApiServiceApplication.java
│       │   │       │
│       │   │       ├── config/
│       │   │       │   ├── SecurityConfig.java
│       │   │       │   ├── JwtConfig.java
│       │   │       │   ├── KafkaProducerConfig.java
│       │   │       │   ├── RedisConfig.java
│       │   │       │   ├── OpenApiConfig.java
│       │   │       │   ├── JacksonConfig.java
│       │   │       │   └── ClockConfig.java
│       │   │       │
│       │   │       ├── common/
│       │   │       │   ├── Money.java
│       │   │       │   ├── ApiError.java
│       │   │       │   ├── ErrorCode.java
│       │   │       │   ├── GlobalExceptionHandler.java
│       │   │       │   ├── CorrelationIdFilter.java
│       │   │       │   └── RequestContext.java
│       │   │       │
│       │   │       ├── identity/
│       │   │       │   ├── api/
│       │   │       │   │   ├── AuthController.java
│       │   │       │   │   ├── RegisterRequest.java
│       │   │       │   │   ├── RegisterResponse.java
│       │   │       │   │   ├── LoginRequest.java
│       │   │       │   │   ├── AuthResponse.java
│       │   │       │   │   └── RefreshTokenRequest.java
│       │   │       │   ├── domain/
│       │   │       │   │   ├── UserEntity.java
│       │   │       │   │   ├── RefreshTokenEntity.java
│       │   │       │   │   ├── UserRole.java
│       │   │       │   │   └── UserStatus.java
│       │   │       │   ├── repo/
│       │   │       │   │   ├── UserRepository.java
│       │   │       │   │   └── RefreshTokenRepository.java
│       │   │       │   └── service/
│       │   │       │       ├── AuthService.java
│       │   │       │       ├── JwtService.java
│       │   │       │       └── PasswordPolicy.java
│       │   │       │
│       │   │       ├── security/
│       │   │       │   ├── JwtAuthenticationFilter.java
│       │   │       │   ├── CurrentUser.java
│       │   │       │   └── CurrentUserArgumentResolver.java
│       │   │       │
│       │   │       ├── account/
│       │   │       │   ├── api/
│       │   │       │   │   ├── AccountController.java
│       │   │       │   │   ├── CreateAccountRequest.java
│       │   │       │   │   ├── AccountResponse.java
│       │   │       │   │   └── DepositRequest.java
│       │   │       │   ├── domain/
│       │   │       │   │   ├── AccountEntity.java
│       │   │       │   │   ├── AccountStatus.java
│       │   │       │   │   └── AccountType.java
│       │   │       │   ├── repo/
│       │   │       │   │   └── AccountRepository.java
│       │   │       │   └── service/
│       │   │       │       ├── AccountService.java
│       │   │       │       ├── AccountBalanceService.java
│       │   │       │       └── AccountMapper.java
│       │   │       │
│       │   │       ├── payment/
│       │   │       │   ├── api/
│       │   │       │   │   ├── PaymentController.java
│       │   │       │   │   ├── CreatePaymentRequest.java
│       │   │       │   │   └── PaymentResponse.java
│       │   │       │   ├── domain/
│       │   │       │   │   ├── PaymentEntity.java
│       │   │       │   │   └── PaymentStatus.java
│       │   │       │   ├── repo/
│       │   │       │   │   └── PaymentRepository.java
│       │   │       │   └── service/
│       │   │       │       ├── PaymentService.java
│       │   │       │       ├── PaymentValidator.java
│       │   │       │       └── PaymentMapper.java
│       │   │       │
│       │   │       ├── payout/
│       │   │       │   ├── api/
│       │   │       │   │   ├── PayoutController.java
│       │   │       │   │   ├── CreatePayoutRequest.java
│       │   │       │   │   └── PayoutResponse.java
│       │   │       │   ├── domain/
│       │   │       │   │   ├── PayoutEntity.java
│       │   │       │   │   └── PayoutStatus.java
│       │   │       │   ├── external/
│       │   │       │   │   ├── ExternalPayoutClient.java
│       │   │       │   │   ├── ProviderPayoutRequest.java
│       │   │       │   │   └── ProviderPayoutResponse.java
│       │   │       │   ├── repo/
│       │   │       │   │   └── PayoutRepository.java
│       │   │       │   └── service/
│       │   │       │       ├── PayoutService.java
│       │   │       │       └── PayoutMapper.java
│       │   │       │
│       │   │       ├── idempotency/
│       │   │       │   ├── IdempotencyKeyEntity.java
│       │   │       │   ├── IdempotencyKeyRepository.java
│       │   │       │   ├── IdempotencyService.java
│       │   │       │   ├── IdempotencyRequestHasher.java
│       │   │       │   └── DuplicateRequestException.java
│       │   │       │
│       │   │       └── outbox/
│       │   │           ├── OutboxEventEntity.java
│       │   │           ├── OutboxEventRepository.java
│       │   │           ├── OutboxEventFactory.java
│       │   │           ├── OutboxPublisher.java
│       │   │           └── OutboxStatus.java
│       │   │
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-docker.yml
│       │       └── db/migration/
│       │           ├── V1__create_identity_tables.sql
│       │           ├── V2__create_account_tables.sql
│       │           ├── V3__create_payment_tables.sql
│       │           ├── V4__create_payout_tables.sql
│       │           ├── V5__create_idempotency_tables.sql
│       │           ├── V6__create_outbox_tables.sql
│       │           └── V7__create_indexes.sql
│       │
│       └── test/
│           ├── java/org/fintech/finpay/core/
│           │   ├── auth/
│           │   │   ├── AuthServiceTest.java
│           │   │   └── AuthControllerTest.java
│           │   ├── account/
│           │   │   └── AccountBalanceServiceTest.java
│           │   ├── payment/
│           │   │   ├── PaymentValidatorTest.java
│           │   │   └── PaymentServiceTest.java
│           │   ├── idempotency/
│           │   │   └── IdempotencyServiceTest.java
│           │   └── integration/
│           │       ├── PaymentFlowIntegrationTest.java
│           │       ├── PaymentIdempotencyIntegrationTest.java
│           │       ├── PaymentConcurrencyIntegrationTest.java
│           │       └── OutboxPublisherIntegrationTest.java
│           └── resources/
│               └── application-test.yml
│
├── ledger-service/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/org/fintech/finpay/ledger/
│       │   │   ├── LedgerServiceApplication.java
│       │   │   ├── config/
│       │   │   │   ├── KafkaConsumerConfig.java
│       │   │   │   ├── OpenApiConfig.java
│       │   │   │   └── JacksonConfig.java
│       │   │   ├── common/
│       │   │   │   ├── GlobalExceptionHandler.java
│       │   │   │   └── CorrelationIdLogging.java
│       │   │   ├── consumer/
│       │   │   │   ├── PaymentEventConsumer.java
│       │   │   │   ├── PayoutEventConsumer.java
│       │   │   │   └── ReconciliationEventConsumer.java
│       │   │   ├── domain/
│       │   │   │   ├── LedgerEntryEntity.java
│       │   │   │   ├── AuditEventEntity.java
│       │   │   │   ├── ProcessedEventEntity.java
│       │   │   │   ├── LedgerEntryType.java
│       │   │   │   └── LedgerDirection.java
│       │   │   ├── repo/
│       │   │   │   ├── LedgerEntryRepository.java
│       │   │   │   ├── AuditEventRepository.java
│       │   │   │   └── ProcessedEventRepository.java
│       │   │   ├── service/
│       │   │   │   ├── LedgerService.java
│       │   │   │   ├── AuditService.java
│       │   │   │   └── ConsumerIdempotencyService.java
│       │   │   └── api/
│       │   │       ├── LedgerQueryController.java
│       │   │       ├── AuditQueryController.java
│       │   │       └── LedgerEntryResponse.java
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-docker.yml
│       │       └── db/migration/
│       │           ├── V1__create_ledger_tables.sql
│       │           └── V2__create_indexes.sql
│       └── test/
│           ├── java/org/fintech/finpay/ledger/
│           │   └── LedgerConsumerIntegrationTest.java
│           └── resources/
│               └── application-test.yml
│
└── reconciliation-service/
    ├── pom.xml
    ├── Dockerfile
    └── src/
        ├── main/
        │   ├── java/org/fintech/finpay/recon/
        │   │   ├── ReconciliationServiceApplication.java
        │   │   ├── config/
        │   │   │   ├── KafkaProducerConfig.java
        │   │   │   ├── OpenApiConfig.java
        │   │   │   └── JacksonConfig.java
        │   │   ├── settlement/
        │   │   │   ├── SettlementImportController.java
        │   │   │   ├── SettlementImportService.java
        │   │   │   ├── SettlementCsvParser.java
        │   │   │   ├── SettlementRecordEntity.java
        │   │   │   ├── SettlementRecordRepository.java
        │   │   │   └── SettlementRecordStatus.java
        │   │   ├── reconciliation/
        │   │   │   ├── ReconciliationController.java
        │   │   │   ├── ReconciliationService.java
        │   │   │   ├── ReconciliationRunEntity.java
        │   │   │   ├── ReconciliationMismatchEntity.java
        │   │   │   ├── ReconciliationRunRepository.java
        │   │   │   ├── ReconciliationMismatchRepository.java
        │   │   │   ├── MismatchType.java
        │   │   │   └── MismatchDetector.java
        │   │   ├── client/
        │   │   │   └── CorePaymentClient.java
        │   │   └── outbox/
        │   │       ├── OutboxEventEntity.java
        │   │       ├── OutboxEventRepository.java
        │   │       └── OutboxPublisher.java
        │   └── resources/
        │       ├── application.yml
        │       ├── application-docker.yml
        │       └── db/migration/
        │           ├── V1__create_settlement_tables.sql
        │           ├── V2__create_reconciliation_tables.sql
        │           ├── V3__create_outbox_tables.sql
        │           └── V4__create_indexes.sql
        └── test/
            ├── java/org/fintech/finpay/recon/
            │   ├── MismatchDetectorTest.java
            │   ├── SettlementCsvParserTest.java
            │   └── ReconciliationIntegrationTest.java
            └── resources/
                └── settlements/
                    ├── matching-settlement.csv
                    └── mismatched-settlement.csv
```

## Implementation Notes

- The root Maven project uses `pom` packaging, so it does not need a root
  `src/` directory.
- Create files incrementally as each milestone requires them.
- Keep package organization consistent. The blueprint uses feature-oriented
  packages such as `identity`, `account`, `payment`, and `payout`.
- Do not place application secrets in `.env.example`.
- The real `.env` file should be ignored by Git.
- Each service owns its own PostgreSQL database:
  - `core-api-service` owns `core_db`.
  - `ledger-service` owns `ledger_db`.
  - `reconciliation-service` owns `recon_db`.
