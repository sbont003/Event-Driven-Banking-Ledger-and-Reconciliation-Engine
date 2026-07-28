package com.ledgerbank.service;

import com.ledgerbank.domain.*;
import com.ledgerbank.repository.AccountBalanceRepository;
import com.ledgerbank.repository.JournalTransactionRepository;
import com.ledgerbank.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class LedgerService {
    private final JournalTransactionRepository journalRepo;
    private final AccountBalanceRepository balanceRepo;

    public LedgerService(JournalTransactionRepository journalRepo, AccountBalanceRepository balanceRepo) {
        this.journalRepo = journalRepo;
        this.balanceRepo = balanceRepo;
    }

    @Transactional
    public JournalTransaction postBalanced(String businessTxnId, TransactionType type, String currency,
                                           BigDecimal amount, List<EntrySpec> specs, String createdBy,
                                           String reversalOfJournalId) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException("INVALID_AMOUNT", "Amount must be greater than zero", HttpStatus.BAD_REQUEST);
        }
        BigDecimal debits = specs.stream().filter(s -> s.direction() == EntryDirection.DEBIT)
                .map(EntrySpec::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = specs.stream().filter(s -> s.direction() == EntryDirection.CREDIT)
                .map(EntrySpec::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (debits.compareTo(credits) != 0) {
            throw new ApiException("UNBALANCED_JOURNAL", "Debits must equal credits", HttpStatus.BAD_REQUEST);
        }
        if (debits.compareTo(amount) != 0) {
            throw new ApiException("UNBALANCED_JOURNAL", "Journal total must equal transaction amount", HttpStatus.BAD_REQUEST);
        }

        JournalTransaction journal = new JournalTransaction();
        journal.setJournalId("JRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        journal.setBusinessTransactionId(businessTxnId);
        journal.setTransactionType(type);
        journal.setCurrency(currency);
        journal.setTotalAmount(amount);
        journal.setStatus(TransactionStatus.POSTED);
        journal.setCreatedBy(createdBy);
        journal.setReversalOfJournalId(reversalOfJournalId);

        int seq = 1;
        for (EntrySpec spec : specs) {
            LedgerEntry entry = new LedgerEntry();
            entry.setJournal(journal);
            entry.setLedgerAccountId(spec.accountId());
            entry.setDirection(spec.direction());
            entry.setAmount(spec.amount());
            entry.setCurrency(currency);
            entry.setEntrySequence(seq++);
            journal.getEntries().add(entry);
            applyBalance(spec.accountId(), currency, spec.direction(), spec.amount(), entry.getId());
        }
        return journalRepo.save(journal);
    }

    private void applyBalance(String accountId, String currency, EntryDirection direction, BigDecimal amount, String entryId) {
        AccountBalance bal = balanceRepo.findById(accountId).orElseGet(() -> {
            AccountBalance b = new AccountBalance();
            b.setAccountId(accountId);
            b.setCurrency(currency);
            return b;
        });
        // Liability deposit accounts: credit increases, debit decreases customer liability balance
        // For customer deposit liability representation used in MVP:
        // TRANSFER out = DEBIT source (decrease), CREDIT destination (increase)
        BigDecimal delta = direction == EntryDirection.CREDIT ? amount : amount.negate();
        bal.setLedgerBalance(bal.getLedgerBalance().add(delta));
        bal.setAvailableBalance(bal.getAvailableBalance().add(delta));
        bal.setLastEntryId(entryId);
        bal.setUpdatedAt(Instant.now());
        balanceRepo.save(bal);
    }

    public record EntrySpec(String accountId, EntryDirection direction, BigDecimal amount) {}
}
