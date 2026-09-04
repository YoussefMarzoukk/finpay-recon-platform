package org.fintech.finpay.recon;

import org.fintech.finpay.recon.config.ClockConfig;
import org.fintech.finpay.recon.config.SecurityConfig;
import org.fintech.finpay.recon.settlement.SettlementImportController;
import org.fintech.finpay.recon.settlement.SettlementImportResponse;
import org.fintech.finpay.recon.settlement.SettlementImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.Reader;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SettlementImportController.class)
@Import({SecurityConfig.class, ClockConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "app.jwt.secret=dev-only-secret-change-before-deployment"
})
class SettlementImportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SettlementImportService settlementImportService;

    @Test
    void adminCanImportSettlementCsv() throws Exception {
        when(settlementImportService.importCsv(any(Reader.class))).thenReturn(new SettlementImportResponse(1));

        mockMvc.perform(multipart("/api/v1/settlements/import")
                        .file(settlementCsv())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedRecords").value(1));
    }

    @Test
    void customerCannotImportSettlementCsv() throws Exception {
        mockMvc.perform(multipart("/api/v1/settlements/import")
                        .file(settlementCsv())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(settlementImportService);
    }

    private MockMultipartFile settlementCsv() {
        return new MockMultipartFile(
                "file",
                "settlement.csv",
                "text/csv",
                """
                        external_reference,internal_transaction_id,transaction_type,amount,currency,status,settled_at
                        EXT-001,11111111-1111-1111-1111-111111111111,PAYMENT,100.00,EUR,COMPLETED,2026-06-06T10:05:00Z
                        """.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );
    }
}
