package org.fintech.finpay.recon.reconciliation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_mismatches")
public class ReconciliationMismatchEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reconciliation_run_id", nullable = false)
    private ReconciliationRunEntity reconciliationRun;

    @Enumerated(EnumType.STRING)
    @Column(name = "mismatch_type", nullable = false, length = 80)
    private MismatchType mismatchType;

    @Column(name = "internal_transaction_id")
    private UUID internalTransactionId;

    @Column(name = "external_reference", length = 120)
    private String externalReference;

    @Column(name = "internal_amount", precision = 19, scale = 2)
    private BigDecimal internalAmount;

    @Column(name = "external_amount", precision = 19, scale = 2)
    private BigDecimal externalAmount;

    @Column(length = 3)
    private String currency;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(nullable = false)
    private boolean resolved;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ReconciliationMismatchEntity() {
    }

    public ReconciliationMismatchEntity(
            UUID id,
            ReconciliationRunEntity reconciliationRun,
            MismatchType mismatchType,
            UUID internalTransactionId,
            String externalReference,
            BigDecimal internalAmount,
            BigDecimal externalAmount,
            String currency,
            String details,
            Instant createdAt
    ) {
        this.id = id;
        this.reconciliationRun = reconciliationRun;
        this.mismatchType = mismatchType;
        this.internalTransactionId = internalTransactionId;
        this.externalReference = externalReference;
        this.internalAmount = internalAmount;
        this.externalAmount = externalAmount;
        this.currency = currency;
        this.details = details;
        this.createdAt = createdAt;
        this.resolved = false;
    }

    public UUID getId() {
        return id;
    }

    public ReconciliationRunEntity getReconciliationRun() {
        return reconciliationRun;
    }

    public MismatchType getMismatchType() {
        return mismatchType;
    }

    public UUID getInternalTransactionId() {
        return internalTransactionId;
    }

    public String getExternalReference() {
        return externalReference;
    }

    public BigDecimal getInternalAmount() {
        return internalAmount;
    }

    public BigDecimal getExternalAmount() {
        return externalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getDetails() {
        return details;
    }

    public boolean isResolved() {
        return resolved;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
