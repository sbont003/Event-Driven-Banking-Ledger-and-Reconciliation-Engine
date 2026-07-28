package com.ledgerbank.web;

import com.ledgerbank.domain.BusinessTransaction;
import com.ledgerbank.domain.JournalTransaction;
import com.ledgerbank.repository.BusinessTransactionRepository;
import com.ledgerbank.repository.JournalTransactionRepository;
import com.ledgerbank.service.TransactionService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {
    private final TransactionService txns;
    private final BusinessTransactionRepository txnRepo;
    private final JournalTransactionRepository journalRepo;

    public TransactionController(TransactionService txns, BusinessTransactionRepository txnRepo,
                                 JournalTransactionRepository journalRepo) {
        this.txns = txns;
        this.txnRepo = txnRepo;
        this.journalRepo = journalRepo;
    }

    public record MoneyRequest(@NotBlank String accountId, @NotNull BigDecimal amount, String currency, String reference) {}
    public record TransferRequest(@NotBlank String sourceAccountId, @NotBlank String destinationAccountId,
                                  @NotNull BigDecimal amount, String currency, String reference) {}

    @GetMapping
    public List<Map<String, Object>> list() {
        return txnRepo.findAll().stream()
                .sorted(Comparator.comparing(BusinessTransaction::getCreatedAt).reversed())
                .map(TransactionService::toTxnMap).toList();
    }

    @PostMapping("/deposits")
    public Map<String, Object> deposit(@RequestHeader("Idempotency-Key") String idem,
                                       @RequestBody MoneyRequest body, Authentication auth) {
        return txns.deposit(idem, body.accountId(), body.amount(),
                body.currency() == null ? "USD" : body.currency(), body.reference(), auth.getName());
    }

    @PostMapping("/withdrawals")
    public Map<String, Object> withdraw(@RequestHeader("Idempotency-Key") String idem,
                                        @RequestBody MoneyRequest body, Authentication auth) {
        return txns.withdraw(idem, body.accountId(), body.amount(),
                body.currency() == null ? "USD" : body.currency(), body.reference(), auth.getName());
    }

    @PostMapping("/transfers")
    public Map<String, Object> transfer(@RequestHeader("Idempotency-Key") String idem,
                                        @RequestBody TransferRequest body, Authentication auth) {
        return txns.transfer(idem, body.sourceAccountId(), body.destinationAccountId(), body.amount(),
                body.currency() == null ? "USD" : body.currency(), body.reference(), auth.getName());
    }

    @GetMapping("/{transactionId}")
    public Map<String, Object> get(@PathVariable String transactionId) {
        BusinessTransaction txn = txnRepo.findByTransactionId(transactionId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Transaction not found", HttpStatus.NOT_FOUND));
        Map<String, Object> m = new LinkedHashMap<>(TransactionService.toTxnMap(txn));
        if (txn.getJournalId() != null) {
            journalRepo.findByJournalId(txn.getJournalId()).ifPresent(j -> m.put("journal", journalMap(j)));
        }
        return m;
    }

    @PostMapping("/{transactionId}/reversal-requests")
    public Map<String, Object> reverse(@PathVariable String transactionId,
                                       @RequestHeader("Idempotency-Key") String idem,
                                       Authentication auth) {
        return txns.reverse(transactionId, idem, auth.getName());
    }

    @GetMapping("/{transactionId}/timeline")
    public List<Map<String, Object>> timeline(@PathVariable String transactionId) {
        BusinessTransaction txn = txnRepo.findByTransactionId(transactionId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Transaction not found", HttpStatus.NOT_FOUND));
        List<Map<String, Object>> events = new ArrayList<>();
        events.add(Map.of("at", txn.getCreatedAt().toString(), "status", "INITIATED"));
        events.add(Map.of("at", txn.getUpdatedAt().toString(), "status", txn.getStatus().name()));
        if (txn.getJournalId() != null) {
            events.add(Map.of("at", txn.getUpdatedAt().toString(), "event", "JOURNAL_POSTED", "journalId", txn.getJournalId()));
        }
        return events;
    }

    private Map<String, Object> journalMap(JournalTransaction j) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("journalId", j.getJournalId());
        m.put("totalAmount", j.getTotalAmount().toPlainString());
        m.put("currency", j.getCurrency());
        m.put("status", j.getStatus().name());
        m.put("reversalOfJournalId", j.getReversalOfJournalId());
        m.put("entries", j.getEntries().stream().map(e -> Map.of(
                "accountId", e.getLedgerAccountId(),
                "direction", e.getDirection().name(),
                "amount", e.getAmount().toPlainString(),
                "sequence", e.getEntrySequence()
        )).toList());
        return m;
    }
}
