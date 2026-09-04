package org.fintech.finpay.recon.reconciliation;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reconciliation")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @PostMapping("/runs")
    public ReconciliationRunResponse run(@Valid @RequestBody StartReconciliationRunRequest request) {
        return reconciliationService.run(request);
    }

    @GetMapping("/mismatches")
    public List<ReconciliationMismatchResponse> mismatches(@RequestParam UUID runId) {
        return reconciliationService.mismatches(runId);
    }
}
