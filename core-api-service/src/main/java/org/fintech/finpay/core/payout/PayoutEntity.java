package org.fintech.finpay.core.payout;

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
@Table(name = "payouts")
public class PayoutEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_account_id", nullable = false)
    private AccountEntity sourceAccount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "external_bank_account_masked", nullable = false, length = 80)
    private String externalBankAccountMasked;

    @Column(name = "provider_reference", length = 120)
    private String providerReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PayoutStatus status;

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

    protected PayoutEntity() {
    }

    public PayoutEntity(
            UUID id,
            UserEntity user,
            AccountEntity sourceAccount,
            BigDecimal amount,
            String currency,
            String externalBankAccountMasked,
            String idempotencyKey,
            UUID correlationId,
            Instant createdAt
    ) {
        this.id = id;
        this.user = user;
        this.sourceAccount = sourceAccount;
        this.amount = amount;
        this.currency = currency;
        this.externalBankAccountMasked = externalBankAccountMasked;
        this.idempotencyKey = idempotencyKey;
        this.correlationId = correlationId;
        this.createdAt = createdAt;
        this.status = PayoutStatus.REQUESTED;
    }

    public void complete(String providerReference, Instant completedAt) {
        this.providerReference = providerReference;
        this.status = PayoutStatus.COMPLETED;
        this.completedAt = completedAt;
    }

    public void fail(String failureCode, String failureReason, Instant failedAt) {
        this.status = PayoutStatus.FAILED;
        this.failureCode = failureCode;
        this.failureReason = failureReason;
        this.failedAt = failedAt;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getExternalBankAccountMasked() {
        return externalBankAccountMasked;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public PayoutStatus getStatus() {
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
