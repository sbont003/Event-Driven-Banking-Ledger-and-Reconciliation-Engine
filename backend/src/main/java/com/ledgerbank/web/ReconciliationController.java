package com.ledgerbank.web;

import com.ledgerbank.domain.ExceptionStatus;
import com.ledgerbank.domain.ReconciliationException;
import com.ledgerbank.repository.ReconciliationExceptionRepository;
import com.ledgerbank.service.ReconciliationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reconciliation")
public class ReconciliationController {
    private final ReconciliationService service;
    private final ReconciliationExceptionRepository exceptions;

    public ReconciliationController(ReconciliationService service, ReconciliationExceptionRepository exceptions) {
        this.service = service;
        this.exceptions = exceptions;
    }

    @PostMapping("/runs")
    @PreAuthorize("hasAnyRole('OPS_ANALYST','OPS_MANAGER','FINANCE','ADMIN')")
    public Map<String, Object> run(Authentication auth) {
        return service.run(auth.getName());
    }

    @GetMapping("/exceptions")
    public List<Map<String, Object>> listExceptions() {
        return exceptions.findAllByOrderByCreatedAtDesc().stream().map(this::toMap).toList();
    }

    @PostMapping("/exceptions/{exceptionId}/resolve")
    @PreAuthorize("hasAnyRole('OPS_ANALYST','OPS_MANAGER','ADMIN')")
    public Map<String, Object> resolve(@PathVariable String exceptionId, @RequestBody Map<String, String> body,
                                       Authentication auth) {
        return service.resolve(exceptionId, body.get("resolution"), auth.getName());
    }

    private Map<String, Object> toMap(ReconciliationException e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("exceptionId", e.getExceptionId());
        m.put("runId", e.getRunId());
        m.put("transactionId", e.getTransactionId());
        m.put("exceptionType", e.getExceptionType().name());
        m.put("internalAmount", e.getInternalAmount() == null ? null : e.getInternalAmount().toPlainString());
        m.put("externalAmount", e.getExternalAmount() == null ? null : e.getExternalAmount().toPlainString());
        m.put("difference", e.getDifference() == null ? null : e.getDifference().toPlainString());
        m.put("priority", e.getPriority());
        m.put("status", e.getStatus().name());
        m.put("resolution", e.getResolution());
        return m;
    }
}
