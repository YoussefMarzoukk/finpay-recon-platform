package org.fintech.finpay.recon.settlement;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/settlements")
public class SettlementImportController {

    private final SettlementImportService settlementImportService;

    public SettlementImportController(SettlementImportService settlementImportService) {
        this.settlementImportService = settlementImportService;
    }

    @PostMapping("/import")
    public SettlementImportResponse importSettlement(@RequestParam("file") MultipartFile file) throws IOException {
        return settlementImportService.importCsv(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
    }
}
