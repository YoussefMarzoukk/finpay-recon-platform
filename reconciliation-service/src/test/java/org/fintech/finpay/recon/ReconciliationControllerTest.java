package org.fintech.finpay.recon;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.recon.config.ClockConfig;
import org.fintech.finpay.recon.config.SecurityConfig;
import org.fintech.finpay.recon.reconciliation.MismatchType;
import org.fintech.finpay.recon.reconciliation.ReconciliationController;
import org.fintech.finpay.recon.reconciliation.ReconciliationMismatchResponse;
import org.fintech.finpay.recon.reconciliation.ReconciliationRunResponse;
import org.fintech.finpay.recon.reconciliation.ReconciliationRunStatus;
import org.fintech.finpay.recon.reconciliation.ReconciliationService;
import org.fintech.finpay.recon.reconciliation.StartReconciliationRunRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReconciliationController.class)
@Import({SecurityConfig.class, ClockConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "app.jwt.secret=dev-only-secret-change-before-deployment"
})
class ReconciliationControllerTest {

    private static final Instant FROM = Instant.parse("2026-06-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-06-06T23:59:59Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReconciliationService reconciliationService;

    @Test
    void adminCanStartReconciliationRun() throws Exception {
        StartReconciliationRunRequest request = new StartReconciliationRunRequest(FROM, TO);
        UUID runId = UUID.randomUUID();

        when(reconciliationService.run(request)).thenReturn(new ReconciliationRunResponse(
                runId,
                ReconciliationRunStatus.COMPLETED,
                2,
                1,
                FROM,
                TO
        ));

        mockMvc.perform(post("/api/v1/reconciliation/runs")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(runId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalRecords").value(2))
                .andExpect(jsonPath("$.mismatchCount").value(1));
    }

    @Test
    void customerCannotStartReconciliationRun() throws Exception {
        StartReconciliationRunRequest request = new StartReconciliationRunRequest(FROM, TO);

        mockMvc.perform(post("/api/v1/reconciliation/runs")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(reconciliationService);
    }

    @Test
    void adminCanListMismatchesForRun() throws Exception {
        UUID runId = UUID.randomUUID();
        UUID mismatchId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        when(reconciliationService.mismatches(runId)).thenReturn(List.of(new ReconciliationMismatchResponse(
                mismatchId,
                runId,
                MismatchType.AMOUNT_MISMATCH,
                transactionId,
                "EXT-001",
                new BigDecimal("100.00"),
                new BigDecimal("90.00"),
                "EUR",
                "Internal amount differs from settlement amount",
                false,
                TO
        )));

        mockMvc.perform(get("/api/v1/reconciliation/mismatches")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .param("runId", runId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mismatchId").value(mismatchId.toString()))
                .andExpect(jsonPath("$[0].runId").value(runId.toString()))
                .andExpect(jsonPath("$[0].mismatchType").value("AMOUNT_MISMATCH"))
                .andExpect(jsonPath("$[0].externalReference").value("EXT-001"));
    }
}
