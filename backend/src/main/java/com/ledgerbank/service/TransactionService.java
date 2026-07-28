package com.ledgerbank.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ledgerbank.domain.*;
import com.ledgerbank.repository.*;
import com.ledgerbank.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class TransactionService {
    private final AccountRepository accountRepo;
    private final AccountBalanceRepository balanceRepo;
    private final BusinessTransactionRepository txnRepo;
    private final IdempotencyRecordRepository idemRepo;
    private final LedgerService ledgerService;
    private final OutboxService outboxService;
    private final AuditService auditService;
    private final ObjectMapper mapper;

    public TransactionService(AccountRepository accountRepo, AccountBalanceRepository balanceRepo,
                              BusinessTransactionRepository txnRepo, IdempotencyRecordRepository idemRepo,
                              LedgerService ledgerService, OutboxService outboxService,
                              AuditService auditService, ObjectMapper mapper) {
        this.accountRepo = accountRepo;
        this.balanceRepo = balanceRepo;
        this.txnRepo = txnRepo;
        this.idemRepo = idemRepo;
        this.ledgerService = ledgerService;
        this.outboxService = outboxService;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @Transactional
    public Map<String, Object> deposit(String idempotencyKey, String accountId, BigDecimal amount,
                                       String currency, String reference, String actor) {
        return processMoneyMovement(idempotencyKey, null, accountId, TransactionType.DEPOSIT,
                amount, currency, reference, actor, true);
    }

    @Transactional
    public Map<String, Object> withdraw(String idempotencyKey, String accountId, BigDecimal amount,
                                        String currency, String reference, String actor) {
        return processMoneyMovement(idempotencyKey, accountId, null, TransactionType.WITHDRAWAL,
                amount, currency, reference, actor, false);
    }

    @Transactional
    public Map<String, Object> transfer(String idempotencyKey, String sourceId, String destId,
                                        BigDecimal amount, String currency, String reference, String actor) {
        String hash = hash(idempotencyKey + sourceId + destId + amount + currency);
        Optional<IdempotencyRecord> existing = idemRepo.findById(idempotencyKey);
        if (existing.isPresent()) {
            IdempotencyRecord rec = existing.get();
            if (!Objects.equals(rec.getRequestHash(), hash)) {
                throw new ApiException("IDEMPOTENCY_KEY_REUSE", "Same key with different payload", HttpStatus.CONFLICT);
            }
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> cached = mapper.readValue(rec.getResponseJson(), Map.class);
                return cached;
            } catch (Exception e) {
                throw new ApiException("IDEMPOTENCY_CACHE_ERROR", "Could not read cached response", HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }

        Account source = requireActive(sourceId);
        Account dest = requireActive(destId);
        if (!source.getCurrency().equals(currency) || !dest.getCurrency().equals(currency)) {
            throw new ApiException("CURRENCY_MISMATCH", "Account currency mismatch", HttpStatus.BAD_REQUEST);
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException("INVALID_AMOUNT", "Amount must be > 0", HttpStatus.BAD_REQUEST);
        }
        ensureAvailable(sourceId, amount, source.getOverdraftLimit());

        BusinessTransaction txn = new BusinessTransaction();
        txn.setTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        txn.setIdempotencyKey(idempotencyKey);
        txn.setSourceAccountId(sourceId);
        txn.setDestinationAccountId(destId);
        txn.setTransactionType(TransactionType.TRANSFER);
        txn.setAmount(amount);
        txn.setCurrency(currency);
        txn.setReference(reference);
        txn.setStatus(TransactionStatus.POSTING);
        txnRepo.save(txn);

        JournalTransaction journal = ledgerService.postBalanced(
                txn.getTransactionId(), TransactionType.TRANSFER, currency, amount,
                List.of(
                        new LedgerService.EntrySpec(sourceId, EntryDirection.DEBIT, amount),
                        new LedgerService.EntrySpec(destId, EntryDirection.CREDIT, amount)
                ),
                actor, null
        );
        txn.setJournalId(journal.getJournalId());
        txn.setStatus(TransactionStatus.RECONCILIATION_PENDING);
        txnRepo.save(txn);

        outboxService.enqueue("transaction", txn.getTransactionId(), "TRANSACTION_POSTED", Map.of(
                "transactionId", txn.getTransactionId(),
                "journalId", journal.getJournalId(),
                "sourceAccountId", sourceId,
                "destinationAccountId", destId,
                "amount", amount.toPlainString(),
                "currency", currency,
                "status", txn.getStatus().name()
        ));
        auditService.record(actor, "transfer", "transaction", txn.getTransactionId(),
                amount.toPlainString() + " " + currency);

        Map<String, Object> response = toTxnMap(txn);
        saveIdempotency(idempotencyKey, hash, txn.getTransactionId(), response);
        return response;
    }

    @Transactional
    public Map<String, Object> reverse(String originalTxnId, String idempotencyKey, String actor) {
        BusinessTransaction original = txnRepo.findByTransactionId(originalTxnId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Transaction not found", HttpStatus.NOT_FOUND));
        if (original.getStatus() == TransactionStatus.REVERSED) {
            throw new ApiException("ALREADY_REVERSED", "Transaction already reversed", HttpStatus.CONFLICT);
        }
        if (txnRepo.findByReversalOfTransactionId(originalTxnId).isPresent()) {
            throw new ApiException("ALREADY_REVERSED", "Reversal already exists", HttpStatus.CONFLICT);
        }
        if (original.getTransactionType() != TransactionType.TRANSFER
                && original.getTransactionType() != TransactionType.DEPOSIT
                && original.getTransactionType() != TransactionType.WITHDRAWAL) {
            throw new ApiException("NOT_REVERSIBLE", "Transaction type not reversible in MVP", HttpStatus.BAD_REQUEST);
        }

        String hash = hash(idempotencyKey + originalTxnId);
        BusinessTransaction rev = new BusinessTransaction();
        rev.setTransactionId("TXN-REV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        rev.setIdempotencyKey(idempotencyKey);
        rev.setSourceAccountId(original.getDestinationAccountId());
        rev.setDestinationAccountId(original.getSourceAccountId());
        rev.setTransactionType(TransactionType.REVERSAL);
        rev.setAmount(original.getAmount());
        rev.setCurrency(original.getCurrency());
        rev.setReference("Reversal of " + originalTxnId);
        rev.setReversalOfTransactionId(originalTxnId);
        rev.setStatus(TransactionStatus.POSTING);
        txnRepo.save(rev);

        List<LedgerService.EntrySpec> specs;
        if (original.getTransactionType() == TransactionType.TRANSFER) {
            specs = List.of(
                    new LedgerService.EntrySpec(original.getDestinationAccountId(), EntryDirection.DEBIT, original.getAmount()),
                    new LedgerService.EntrySpec(original.getSourceAccountId(), EntryDirection.CREDIT, original.getAmount())
            );
        } else if (original.getTransactionType() == TransactionType.DEPOSIT) {
            // reverse deposit: debit customer, credit cash
            specs = List.of(
                    new LedgerService.EntrySpec(original.getDestinationAccountId(), EntryDirection.DEBIT, original.getAmount()),
                    new LedgerService.EntrySpec("ACC-CASH", EntryDirection.CREDIT, original.getAmount())
            );
        } else {
            // reverse withdrawal: debit cash, credit customer
            specs = List.of(
                    new LedgerService.EntrySpec("ACC-CASH", EntryDirection.DEBIT, original.getAmount()),
                    new LedgerService.EntrySpec(original.getSourceAccountId(), EntryDirection.CREDIT, original.getAmount())
            );
        }

        JournalTransaction journal = ledgerService.postBalanced(
                rev.getTransactionId(), TransactionType.REVERSAL, original.getCurrency(), original.getAmount(),
                specs, actor, original.getJournalId()
        );
        rev.setJournalId(journal.getJournalId());
        rev.setStatus(TransactionStatus.POSTED);
        txnRepo.save(rev);
        original.setStatus(TransactionStatus.REVERSED);
        txnRepo.save(original);

        outboxService.enqueue("transaction", rev.getTransactionId(), "TRANSACTION_REVERSED", Map.of(
                "transactionId", rev.getTransactionId(),
                "reversalOf", originalTxnId,
                "journalId", journal.getJournalId()
        ));
        auditService.record(actor, "reversal", "transaction", rev.getTransactionId(), originalTxnId);
        Map<String, Object> response = toTxnMap(rev);
        saveIdempotency(idempotencyKey, hash, rev.getTransactionId(), response);
        return response;
    }

    private Map<String, Object> processMoneyMovement(String idempotencyKey, String sourceId, String destId,
                                                     TransactionType type, BigDecimal amount, String currency,
                                                     String reference, String actor, boolean isDeposit) {
        String hash = hash(idempotencyKey + String.valueOf(sourceId) + String.valueOf(destId) + amount + currency + type);
        Optional<IdempotencyRecord> existing = idemRepo.findById(idempotencyKey);
        if (existing.isPresent()) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> cached = mapper.readValue(existing.get().getResponseJson(), Map.class);
                return cached;
            } catch (Exception e) {
                throw new ApiException("IDEMPOTENCY_CACHE_ERROR", "Could not read cached response", HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException("INVALID_AMOUNT", "Amount must be > 0", HttpStatus.BAD_REQUEST);
        }
        String customerAccount = isDeposit ? destId : sourceId;
        requireActive(customerAccount);
        if (!isDeposit) ensureAvailable(sourceId, amount, requireActive(sourceId).getOverdraftLimit());

        BusinessTransaction txn = new BusinessTransaction();
        txn.setTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        txn.setIdempotencyKey(idempotencyKey);
        txn.setSourceAccountId(isDeposit ? "ACC-CASH" : sourceId);
        txn.setDestinationAccountId(isDeposit ? destId : "ACC-CASH");
        txn.setTransactionType(type);
        txn.setAmount(amount);
        txn.setCurrency(currency);
        txn.setReference(reference);
        txn.setStatus(TransactionStatus.POSTING);
        txnRepo.save(txn);

        List<LedgerService.EntrySpec> specs = isDeposit
                ? List.of(
                    new LedgerService.EntrySpec("ACC-CASH", EntryDirection.DEBIT, amount),
                    new LedgerService.EntrySpec(destId, EntryDirection.CREDIT, amount)
                )
                : List.of(
                    new LedgerService.EntrySpec(sourceId, EntryDirection.DEBIT, amount),
                    new LedgerService.EntrySpec("ACC-CASH", EntryDirection.CREDIT, amount)
                );

        JournalTransaction journal = ledgerService.postBalanced(
                txn.getTransactionId(), type, currency, amount, specs, actor, null);
        txn.setJournalId(journal.getJournalId());
        txn.setStatus(TransactionStatus.RECONCILIATION_PENDING);
        txnRepo.save(txn);
        outboxService.enqueue("transaction", txn.getTransactionId(), "TRANSACTION_POSTED", toTxnMap(txn));
        auditService.record(actor, type.name().toLowerCase(), "transaction", txn.getTransactionId(), amount.toPlainString());
        Map<String, Object> response = toTxnMap(txn);
        saveIdempotency(idempotencyKey, hash, txn.getTransactionId(), response);
        return response;
    }

    private Account requireActive(String accountId) {
        Account a = accountRepo.findById(accountId)
                .orElseThrow(() -> new ApiException("ACCOUNT_NOT_FOUND", "Account not found", HttpStatus.NOT_FOUND));
        if (a.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException("ACCOUNT_NOT_ACTIVE", "Account is not active", HttpStatus.BAD_REQUEST);
        }
        return a;
    }

    private void ensureAvailable(String accountId, BigDecimal amount, BigDecimal overdraft) {
        AccountBalance bal = balanceRepo.findById(accountId).orElseThrow(() ->
                new ApiException("BALANCE_NOT_FOUND", "Balance not found", HttpStatus.BAD_REQUEST));
        BigDecimal available = bal.getAvailableBalance().add(overdraft == null ? BigDecimal.ZERO : overdraft);
        if (available.compareTo(amount) < 0) {
            throw new ApiException("INSUFFICIENT_AVAILABLE_BALANCE",
                    "The account does not have sufficient available balance.", HttpStatus.BAD_REQUEST);
        }
    }

    private void saveIdempotency(String key, String hash, String txnId, Map<String, Object> response) {
        try {
            IdempotencyRecord rec = new IdempotencyRecord();
            rec.setIdempotencyKey(key);
            rec.setRequestHash(hash);
            rec.setTransactionId(txnId);
            rec.setResponseJson(mapper.writeValueAsString(response));
            rec.setStatus("COMPLETED");
            rec.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
            idemRepo.save(rec);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static Map<String, Object> toTxnMap(BusinessTransaction txn) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("transactionId", txn.getTransactionId());
        m.put("status", txn.getStatus().name());
        m.put("transactionType", txn.getTransactionType().name());
        m.put("amount", txn.getAmount().toPlainString());
        m.put("currency", txn.getCurrency());
        m.put("sourceAccountId", txn.getSourceAccountId());
        m.put("destinationAccountId", txn.getDestinationAccountId());
        m.put("journalId", txn.getJournalId());
        m.put("reference", txn.getReference());
        m.put("reversalOfTransactionId", txn.getReversalOfTransactionId());
        m.put("createdAt", txn.getCreatedAt().toString());
        return m;
    }

    private static String hash(String raw) {
        try {
            byte[] dig = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
