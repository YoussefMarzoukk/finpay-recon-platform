package org.fintech.finpay.core.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.fintech.finpay.core.account.AccountEntity;
import org.fintech.finpay.core.user.UserEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class PaymentEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_account_id", nullable = false)
    private AccountEntity sourceAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_account_id", nullable = false)
    private AccountEntity destinationAccount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(name = "failure_code", length = 80)
    private String failureCode;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "idempotency_key", nullable = false, length = 255)
    private String idempotencyKey;

    @Column(name = "correlation_id", nullable = false)
    private UUID correlationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "failed_at")
    private Instant failedAt;

    protected PaymentEntity() {
    }

    private PaymentEntity(
            UUID id,
            UserEntity user,
            AccountEntity sourceAccount,
            AccountEntity destinationAccount,
            BigDecimal amount,
            String currency,
            PaymentStatus status,
            String failureCode,
            String failureReason,
            String idempotencyKey,
            UUID correlationId,
            Instant createdAt,
            Instant completedAt,
            Instant failedAt
    ) {
        this.id = id;
        this.user = user;
        this.sourceAccount = sourceAccount;
        this.destinationAccount = destinationAccount;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.failureCode = failureCode;
        this.failureReason = failureReason;
        this.idempotencyKey = idempotencyKey;
        this.correlationId = correlationId;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
        this.failedAt = failedAt;
    }

    public static PaymentEntity completed(
            UUID id,
            UserEntity user,
            AccountEntity sourceAccount,
            AccountEntity destinationAccount,
            BigDecimal amount,
            String currency,
            String idempotencyKey,
            UUID correlationId,
            Instant now
    ) {
        return new PaymentEntity(
                id,
                user,
                sourceAccount,
                destinationAccount,
                amount,
                currency,
                PaymentStatus.COMPLETED,
                null,
                null,
                idempotencyKey,
                correlationId,
                now,
                now,
                null
        );
    }

    public static PaymentEntity failed(
            UUID id,
            UserEntity user,
            AccountEntity sourceAccount,
            AccountEntity destinationAccount,
            BigDecimal amount,
            String currency,
            String failureCode,
            String failureReason,
            String idempotencyKey,
            UUID correlationId,
            Instant now
    ) {
        return new PaymentEntity(
                id,
                user,
                sourceAccount,
                destinationAccount,
                amount,
                currency,
                PaymentStatus.FAILED,
                failureCode,
                failureReason,
                idempotencyKey,
                correlationId,
                now,
                null,
                now
        );
    }

    public UUID getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public AccountEntity getSourceAccount() {
        return sourceAccount;
    }

    public AccountEntity getDestinationAccount() {
        return destinationAccount;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getFailureCode() {
        return failureCode;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public UUID getCorrelationId() {
        return correlationId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getFailedAt() {
        return failedAt;
    }
}
