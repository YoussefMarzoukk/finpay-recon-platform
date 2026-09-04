package org.fintech.finpay.recon;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.fintech.finpay.recon.client.CorePaymentClient;
import org.fintech.finpay.recon.client.CoreSettlementCandidate;
import org.fintech.finpay.recon.outbox.OutboxEventEntity;
import org.fintech.finpay.recon.outbox.OutboxEventRepository;
import org.fintech.finpay.recon.outbox.ReconciliationOutboxEventFactory;
import org.fintech.finpay.recon.reconciliation.MismatchDetector;
import org.fintech.finpay.recon.reconciliation.MismatchType;
import org.fintech.finpay.recon.reconciliation.ReconciliationMismatchEntity;
import org.fintech.finpay.recon.reconciliation.ReconciliationMismatchRepository;
import org.fintech.finpay.recon.reconciliation.ReconciliationRunRepository;
import org.fintech.finpay.recon.reconciliation.ReconciliationRunStatus;
import org.fintech.finpay.recon.reconciliation.ReconciliationService;
import org.fintech.finpay.recon.reconciliation.StartReconciliationRunRequest;
import org.fintech.finpay.recon.settlement.SettlementRecordEntity;
import org.fintech.finpay.recon.settlement.SettlementRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Mock
    private SettlementRecordRepository settlementRecordRepository;

    @Mock
    private ReconciliationRunRepository reconciliationRunRepository;

    @Mock
    private ReconciliationMismatchRepository reconciliationMismatchRepository;

    @Mock
    private CorePaymentClient corePaymentClient;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private ReconciliationService reconciliationService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        reconciliationService = new ReconciliationService(
                settlementRecordRepository,
                reconciliationRunRepository,
                reconciliationMismatchRepository,
                corePaymentClient,
                new MismatchDetector(),
                outboxEventRepository,
                new ReconciliationOutboxEventFactory(new ObjectMapper(), clock),
                clock,
                new SimpleMeterRegistry()
        );
    }

    @Test
    void runStoresMismatchesAndPublishesMismatchEvents() {
        UUID transactionId = UUID.randomUUID();
        Instant from = Instant.parse("2026-06-01T00:00:00Z");
        Instant to = Instant.parse("2026-06-06T23:59:59Z");

        when(reconciliationRunRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(settlementRecordRepository.findBySettledAtBetween(from, to)).thenReturn(List.of(
                settlement(transactionId, "90.00")
        ));
        when(corePaymentClient.settlementCandidates(from, to)).thenReturn(List.of(
                candidate(transactionId, "100.00")
        ));
        when(reconciliationMismatchRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = reconciliationService.run(new StartReconciliationRunRequest(from, to));

        assertThat(response.status()).isEqualTo(ReconciliationRunStatus.COMPLETED);
        assertThat(response.totalRecords()).isEqualTo(1);
        assertThat(response.mismatchCount()).isEqualTo(1);

        ArgumentCaptor<List<ReconciliationMismatchEntity>> mismatchCaptor = ArgumentCaptor.forClass(List.class);
        verify(reconciliationMismatchRepository).saveAll(mismatchCaptor.capture());
        assertThat(mismatchCaptor.getValue().getFirst().getMismatchType()).isEqualTo(MismatchType.AMOUNT_MISMATCH);
        verify(outboxEventRepository, times(1)).save(any(OutboxEventEntity.class));
    }

    private SettlementRecordEntity settlement(UUID internalTransactionId, String amount) {
        return new SettlementRecordEntity(
                UUID.randomUUID(),
                "EXT-001",
                internalTransactionId,
                "PAYMENT",
                new BigDecimal(amount),
                "EUR",
                "COMPLETED",
                Instant.parse("2026-06-06T10:05:00Z"),
                "raw",
                NOW
        );
    }

    private CoreSettlementCandidate candidate(UUID internalTransactionId, String amount) {
        return new CoreSettlementCandidate(
                internalTransactionId,
                internalTransactionId.toString(),
                "PAYMENT",
                new BigDecimal(amount),
                "EUR",
                "COMPLETED",
                Instant.parse("2026-06-06T10:00:00Z")
        );
    }
}
