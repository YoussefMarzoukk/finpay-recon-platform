package org.fintech.finpay.recon.reconciliation;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.fintech.finpay.recon.client.CorePaymentClient;
import org.fintech.finpay.recon.client.CoreSettlementCandidate;
import org.fintech.finpay.recon.outbox.OutboxEventRepository;
import org.fintech.finpay.recon.outbox.ReconciliationOutboxEventFactory;
import org.fintech.finpay.recon.settlement.SettlementRecordEntity;
import org.fintech.finpay.recon.settlement.SettlementRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ReconciliationService {

    private final SettlementRecordRepository settlementRecordRepository;
    private final ReconciliationRunRepository reconciliationRunRepository;
    private final ReconciliationMismatchRepository reconciliationMismatchRepository;
    private final CorePaymentClient corePaymentClient;
    private final MismatchDetector mismatchDetector;
    private final OutboxEventRepository outboxEventRepository;
    private final ReconciliationOutboxEventFactory outboxEventFactory;
    private final Clock clock;
    private final Counter runsCounter;
    private final Counter mismatchesCounter;

    public ReconciliationService(
            SettlementRecordRepository settlementRecordRepository,
            ReconciliationRunRepository reconciliationRunRepository,
            ReconciliationMismatchRepository reconciliationMismatchRepository,
            CorePaymentClient corePaymentClient,
            MismatchDetector mismatchDetector,
            OutboxEventRepository outboxEventRepository,
            ReconciliationOutboxEventFactory outboxEventFactory,
            Clock clock,
            MeterRegistry meterRegistry
    ) {
        this.settlementRecordRepository = settlementRecordRepository;
        this.reconciliationRunRepository = reconciliationRunRepository;
        this.reconciliationMismatchRepository = reconciliationMismatchRepository;
        this.corePaymentClient = corePaymentClient;
        this.mismatchDetector = mismatchDetector;
        this.outboxEventRepository = outboxEventRepository;
        this.outboxEventFactory = outboxEventFactory;
        this.clock = clock;
        this.runsCounter = Counter.builder("reconciliation.runs.total").register(meterRegistry);
        this.mismatchesCounter = Counter.builder("reconciliation.mismatches.total").register(meterRegistry);
    }

    @Transactional
    public ReconciliationRunResponse run(StartReconciliationRunRequest request) {
        if (!request.from().isBefore(request.to())) {
            throw new IllegalArgumentException("Reconciliation 'from' timestamp must be before 'to'");
        }

        Instant now = Instant.now(clock);
        ReconciliationRunEntity run = reconciliationRunRepository.save(new ReconciliationRunEntity(
                UUID.randomUUID(),
                now
        ));

        List<SettlementRecordEntity> settlementRecords = settlementRecordRepository.findBySettledAtBetween(
                request.from(),
                request.to()
        );
        List<CoreSettlementCandidate> candidates = corePaymentClient.settlementCandidates(request.from(), request.to());
        List<DetectedMismatch> detectedMismatches = mismatchDetector.detect(settlementRecords, candidates);
        List<ReconciliationMismatchEntity> mismatches = detectedMismatches.stream()
                .map(mismatch -> toEntity(run, mismatch, Instant.now(clock)))
                .toList();

        List<ReconciliationMismatchEntity> savedMismatches = reconciliationMismatchRepository.saveAll(mismatches);
        savedMismatches.forEach(mismatch -> outboxEventRepository.save(outboxEventFactory.mismatch(mismatch)));

        run.complete(settlementRecords.size(), savedMismatches.size(), Instant.now(clock));
        runsCounter.increment();
        mismatchesCounter.increment(savedMismatches.size());

        return toRunResponse(run);
    }

    @Transactional(readOnly = true)
    public List<ReconciliationMismatchResponse> mismatches(UUID runId) {
        return reconciliationMismatchRepository.findByReconciliationRunId(runId)
                .stream()
                .map(this::toMismatchResponse)
                .toList();
    }

    private ReconciliationMismatchEntity toEntity(
            ReconciliationRunEntity run,
            DetectedMismatch mismatch,
            Instant createdAt
    ) {
        return new ReconciliationMismatchEntity(
                UUID.randomUUID(),
                run,
                mismatch.mismatchType(),
                mismatch.internalTransactionId(),
                mismatch.externalReference(),
                mismatch.internalAmount(),
                mismatch.externalAmount(),
                mismatch.currency(),
                mismatch.details(),
                createdAt
        );
    }

    private ReconciliationRunResponse toRunResponse(ReconciliationRunEntity run) {
        return new ReconciliationRunResponse(
                run.getId(),
                run.getStatus(),
                run.getTotalRecords(),
                run.getMismatchCount(),
                run.getStartedAt(),
                run.getCompletedAt()
        );
    }

    private ReconciliationMismatchResponse toMismatchResponse(ReconciliationMismatchEntity mismatch) {
        return new ReconciliationMismatchResponse(
                mismatch.getId(),
                mismatch.getReconciliationRun().getId(),
                mismatch.getMismatchType(),
                mismatch.getInternalTransactionId(),
                mismatch.getExternalReference(),
                mismatch.getInternalAmount(),
                mismatch.getExternalAmount(),
                mismatch.getCurrency(),
                mismatch.getDetails(),
                mismatch.isResolved(),
                mismatch.getCreatedAt()
        );
    }
}
