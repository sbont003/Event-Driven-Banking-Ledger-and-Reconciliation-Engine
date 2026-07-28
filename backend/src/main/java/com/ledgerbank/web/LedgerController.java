package com.ledgerbank.web;

import com.ledgerbank.domain.EntryDirection;
import com.ledgerbank.domain.JournalTransaction;
import com.ledgerbank.domain.LedgerEntry;
import com.ledgerbank.repository.JournalTransactionRepository;
import com.ledgerbank.repository.LedgerEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/ledger")
public class LedgerController {
    private final JournalTransactionRepository journals;
    private final LedgerEntryRepository entries;

    public LedgerController(JournalTransactionRepository journals, LedgerEntryRepository entries) {
        this.journals = journals;
        this.entries = entries;
    }

    @GetMapping("/journals/{journalId}")
    public Map<String, Object> journal(@PathVariable String journalId) {
        JournalTransaction j = journals.findByJournalId(journalId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Journal not found", HttpStatus.NOT_FOUND));
        BigDecimal debits = j.getEntries().stream().filter(e -> e.getDirection() == EntryDirection.DEBIT)
                .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = j.getEntries().stream().filter(e -> e.getDirection() == EntryDirection.CREDIT)
                .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Map.of(
                "journalId", j.getJournalId(),
                "businessTransactionId", j.getBusinessTransactionId(),
                "totalAmount", j.getTotalAmount().toPlainString(),
                "debits", debits.toPlainString(),
                "credits", credits.toPlainString(),
                "balanced", debits.compareTo(credits) == 0,
                "entries", j.getEntries().stream().map(e -> Map.of(
                        "accountId", e.getLedgerAccountId(),
                        "direction", e.getDirection().name(),
                        "amount", e.getAmount().toPlainString()
                )).toList()
        );
    }

    @GetMapping("/accounts/{accountId}/entries")
    public List<Map<String, Object>> accountEntries(@PathVariable String accountId) {
        return entries.findByLedgerAccountIdOrderByCreatedAtAsc(accountId).stream()
                .map(e -> Map.<String, Object>of(
                        "entryId", e.getId(),
                        "direction", e.getDirection().name(),
                        "amount", e.getAmount().toPlainString(),
                        "currency", e.getCurrency(),
                        "createdAt", e.getCreatedAt().toString()
                )).toList();
    }

    @GetMapping("/trial-balance")
    public Map<String, Object> trialBalance() {
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        for (JournalTransaction j : journals.findAll()) {
            for (LedgerEntry e : j.getEntries()) {
                if (e.getDirection() == EntryDirection.DEBIT) debits = debits.add(e.getAmount());
                else credits = credits.add(e.getAmount());
            }
        }
        return Map.of("totalDebits", debits.toPlainString(), "totalCredits", credits.toPlainString(),
                "balanced", debits.compareTo(credits) == 0);
    }
}
