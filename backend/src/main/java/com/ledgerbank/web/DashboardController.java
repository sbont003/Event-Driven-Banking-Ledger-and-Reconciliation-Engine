package com.ledgerbank.web;

import com.ledgerbank.domain.ExceptionStatus;
import com.ledgerbank.domain.TransactionStatus;
import com.ledgerbank.repository.AccountBalanceRepository;
import com.ledgerbank.repository.BusinessTransactionRepository;
import com.ledgerbank.repository.ReconciliationExceptionRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final BusinessTransactionRepository txns;
    private final ReconciliationExceptionRepository exceptions;
    private final AccountBalanceRepository balances;

    public DashboardController(BusinessTransactionRepository txns, ReconciliationExceptionRepository exceptions,
                               AccountBalanceRepository balances) {
        this.txns = txns;
        this.exceptions = exceptions;
        this.balances = balances;
    }

    @GetMapping("/transaction-summary")
    public Map<String, Object> txnSummary() {
        long total = txns.count();
        long posted = txns.findAll().stream().filter(t -> t.getStatus() == TransactionStatus.POSTED
                || t.getStatus() == TransactionStatus.RECONCILED
                || t.getStatus() == TransactionStatus.RECONCILIATION_PENDING).count();
        long failed = txns.findAll().stream().filter(t -> t.getStatus() == TransactionStatus.FAILED).count();
        BigDecimal volume = txns.findAll().stream().map(t -> t.getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Map.of("totalTransactions", total, "successful", posted, "failed", failed,
                "volume", volume.toPlainString());
    }

    @GetMapping("/reconciliation-summary")
    public Map<String, Object> reconSummary() {
        long open = exceptions.findAll().stream().filter(e -> e.getStatus() == ExceptionStatus.OPEN
                || e.getStatus() == ExceptionStatus.ASSIGNED
                || e.getStatus() == ExceptionStatus.UNDER_INVESTIGATION).count();
        BigDecimal underInvestigation = exceptions.findAll().stream()
                .filter(e -> e.getStatus() != ExceptionStatus.RESOLVED && e.getStatus() != ExceptionStatus.CLOSED)
                .map(e -> e.getDifference() == null ? BigDecimal.ZERO : e.getDifference())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return Map.of("openExceptions", open, "amountUnderInvestigation", underInvestigation.toPlainString(),
                "accountsTracked", balances.count());
    }
}
