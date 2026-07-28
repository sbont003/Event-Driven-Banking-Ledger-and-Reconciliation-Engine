package com.ledgerbank.web;

import com.ledgerbank.domain.Account;
import com.ledgerbank.domain.AccountBalance;
import com.ledgerbank.domain.BusinessTransaction;
import com.ledgerbank.repository.AccountBalanceRepository;
import com.ledgerbank.repository.AccountRepository;
import com.ledgerbank.repository.BusinessTransactionRepository;
import com.ledgerbank.service.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {
    private final AccountRepository accounts;
    private final AccountBalanceRepository balances;
    private final BusinessTransactionRepository txns;

    public AccountController(AccountRepository accounts, AccountBalanceRepository balances, BusinessTransactionRepository txns) {
        this.accounts = accounts;
        this.balances = balances;
        this.txns = txns;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return accounts.findAll().stream().map(this::toMap).toList();
    }

    @GetMapping("/{accountId}")
    public Map<String, Object> get(@PathVariable String accountId) {
        Account a = accounts.findById(accountId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Account not found", HttpStatus.NOT_FOUND));
        return toMap(a);
    }

    @GetMapping("/{accountId}/balance")
    public Map<String, Object> balance(@PathVariable String accountId) {
        AccountBalance b = balances.findById(accountId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Balance not found", HttpStatus.NOT_FOUND));
        return Map.of(
                "accountId", b.getAccountId(),
                "ledgerBalance", b.getLedgerBalance().toPlainString(),
                "availableBalance", b.getAvailableBalance().toPlainString(),
                "currency", b.getCurrency(),
                "updatedAt", b.getUpdatedAt().toString(),
                "sourceOfTruth", "ledger"
        );
    }

    @GetMapping("/{accountId}/transactions")
    public List<Map<String, Object>> transactions(@PathVariable String accountId) {
        return txns.findBySourceAccountIdOrDestinationAccountIdOrderByCreatedAtDesc(accountId, accountId)
                .stream().map(TransactionService::toTxnMap).toList();
    }

    private Map<String, Object> toMap(Account a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("accountId", a.getId());
        m.put("customerId", a.getCustomerId());
        m.put("accountNumberMasked", a.getAccountNumberMasked());
        m.put("accountType", a.getAccountType().name());
        m.put("currency", a.getCurrency());
        m.put("status", a.getStatus().name());
        balances.findById(a.getId()).ifPresent(b -> {
            m.put("ledgerBalance", b.getLedgerBalance().toPlainString());
            m.put("availableBalance", b.getAvailableBalance().toPlainString());
        });
        return m;
    }
}
