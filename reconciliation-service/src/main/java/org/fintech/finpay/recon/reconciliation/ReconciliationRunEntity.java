package org.fintech.finpay.recon.reconciliation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_runs")
public class ReconciliationRunEntity {

    @Id
    private UUID id;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReconciliationRunStatus status;

    @Column(name = "total_records", nullable = false)
    private int totalRecords;

    @Column(name = "mismatch_count", nullable = false)
    private int mismatchCount;

    protected ReconciliationRunEntity() {
    }

    public ReconciliationRunEntity(UUID id, Instant startedAt) {
        this.id = id;
        this.startedAt = startedAt;
        this.status = ReconciliationRunStatus.RUNNING;
        this.totalRecords = 0;
        this.mismatchCount = 0;
    }

    public void complete(int totalRecords, int mismatchCount, Instant completedAt) {
        this.totalRecords = totalRecords;
        this.mismatchCount = mismatchCount;
        this.completedAt = completedAt;
        this.status = ReconciliationRunStatus.COMPLETED;
    }

    public UUID getId() {
        return id;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public ReconciliationRunStatus getStatus() {
        return status;
    }

    public int getTotalRecords() {
        return totalRecords;
    }

    public int getMismatchCount() {
        return mismatchCount;
    }
}
