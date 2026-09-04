package org.fintech.finpay.recon.settlement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "settlement_records")
public class SettlementRecordEntity {

    @Id
    private UUID id;

    @Column(name = "external_reference", nullable = false, length = 120)
    private String externalReference;

    @Column(name = "internal_transaction_id")
    private UUID internalTransactionId;

    @Column(name = "transaction_type", nullable = false, length = 30)
    private String transactionType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "settled_at", nullable = false)
    private Instant settledAt;

    @Column(name = "raw_line", nullable = false, columnDefinition = "TEXT")
    private String rawLine;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SettlementRecordEntity() {
    }

    public SettlementRecordEntity(
            UUID id,
            String externalReference,
            UUID internalTransactionId,
            String transactionType,
            BigDecimal amount,
            String currency,
            String status,
            Instant settledAt,
            String rawLine,
            Instant createdAt
    ) {
        this.id = id;
        this.externalReference = externalReference;
        this.internalTransactionId = internalTransactionId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.settledAt = settledAt;
        this.rawLine = rawLine;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getExternalReference() {
        return externalReference;
    }

    public UUID getInternalTransactionId() {
        return internalTransactionId;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getStatus() {
        return status;
    }

    public Instant getSettledAt() {
        return settledAt;
    }

    public String getRawLine() {
        return rawLine;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
