package org.fintech.finpay.recon;

import org.fintech.finpay.recon.client.CorePaymentClient;
import org.fintech.finpay.recon.client.CoreSettlementCandidate;
import org.fintech.finpay.recon.outbox.OutboxEventRepository;
import org.fintech.finpay.recon.reconciliation.MismatchType;
import org.fintech.finpay.recon.reconciliation.ReconciliationMismatchRepository;
import org.fintech.finpay.recon.reconciliation.ReconciliationRunStatus;
import org.fintech.finpay.recon.reconciliation.ReconciliationService;
import org.fintech.finpay.recon.reconciliation.StartReconciliationRunRequest;
import org.fintech.finpay.recon.settlement.SettlementImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.StringReader;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "app.outbox.enabled=false"
})
class ReconciliationIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private SettlementImportService settlementImportService;

    @Autowired
    private ReconciliationService reconciliationService;

    @Autowired
    private ReconciliationMismatchRepository mismatchRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @MockitoBean
    private CorePaymentClient corePaymentClient;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void importCsvAndRunReconciliationDetectsAmountMismatchAndCreatesOutboxEvent() {
        UUID transactionId = UUID.randomUUID();
        Instant from = Instant.parse("2026-06-01T00:00:00Z");
        Instant to = Instant.parse("2026-06-06T23:59:59Z");

        settlementImportService.importCsv(new StringReader("""
                external_reference,internal_transaction_id,transaction_type,amount,currency,status,settled_at
                EXT-001,%s,PAYMENT,90.00,EUR,COMPLETED,2026-06-06T10:05:00Z
                """.formatted(transactionId)));
        when(corePaymentClient.settlementCandidates(from, to)).thenReturn(List.of(new CoreSettlementCandidate(
                transactionId,
                transactionId.toString(),
                "PAYMENT",
                new BigDecimal("100.00"),
                "EUR",
                "COMPLETED",
                Instant.parse("2026-06-06T10:00:00Z")
        )));

        var response = reconciliationService.run(new StartReconciliationRunRequest(from, to));

        assertThat(response.status()).isEqualTo(ReconciliationRunStatus.COMPLETED);
        assertThat(response.totalRecords()).isEqualTo(1);
        assertThat(response.mismatchCount()).isEqualTo(1);
        assertThat(mismatchRepository.findByReconciliationRunId(response.runId()).getFirst().getMismatchType())
                .isEqualTo(MismatchType.AMOUNT_MISMATCH);
        assertThat(outboxEventRepository.count()).isEqualTo(1);
    }
}
