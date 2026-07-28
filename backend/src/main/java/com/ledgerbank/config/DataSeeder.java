package com.ledgerbank.config;

import com.ledgerbank.domain.*;
import com.ledgerbank.repository.*;
import com.ledgerbank.service.TransactionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;

@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner seed(UserAccountRepository users, AccountRepository accounts, AccountBalanceRepository balances,
                           PasswordEncoder encoder, TransactionService txns) {
        return args -> {
            if (users.count() > 0) return;

            seedUser(users, encoder, "ops@ledger.local", "ops123", "Ops Analyst", UserRole.OPS_ANALYST);
            seedUser(users, encoder, "manager@ledger.local", "mgr123", "Ops Manager", UserRole.OPS_MANAGER);
            seedUser(users, encoder, "finance@ledger.local", "fin123", "Finance User", UserRole.FINANCE);
            seedUser(users, encoder, "customer@ledger.local", "cust123", "Alex Customer", UserRole.CUSTOMER);
            seedUser(users, encoder, "admin@ledger.local", "admin123", "Admin", UserRole.ADMIN);

            // Opening cash is a bank inventory balance (excluded from customer recon). Customer
            // balances start at zero and are funded via journaled deposits so ledger == projection.
            seedAccount(accounts, balances, "ACC-CASH", "BANK", AccountType.CASH, "**** CASH", new BigDecimal("1000000"));
            seedAccount(accounts, balances, "ACC-FEE", "BANK", AccountType.FEE_REVENUE, "**** FEE", BigDecimal.ZERO);
            seedAccount(accounts, balances, "ACC-1001", "CUST-1", AccountType.CHECKING, "**** 1001", BigDecimal.ZERO);
            seedAccount(accounts, balances, "ACC-2008", "CUST-2", AccountType.SAVINGS, "**** 2008", BigDecimal.ZERO);

            txns.deposit("idem-seed-1001", "ACC-1001", new BigDecimal("2500.00"), "USD", "Opening funding", "admin@ledger.local");
            txns.deposit("idem-seed-2008", "ACC-2008", new BigDecimal("800.00"), "USD", "Opening funding", "admin@ledger.local");
            var transfer = txns.transfer(
                    "idem-demo-10542",
                    "ACC-1001",
                    "ACC-2008",
                    new BigDecimal("500.00"),
                    "USD",
                    "Monthly rent",
                    "admin@ledger.local"
            );
            txns.deposit("idem-demo-deposit", "ACC-1001", new BigDecimal("100.00"), "USD", "Payroll", "admin@ledger.local");
            System.out.println("Seeded demo transfer id=" + transfer.get("transactionId") + " (ACC-1001 -> ACC-2008 $500)");
        };
    }

    private void seedUser(UserAccountRepository users, PasswordEncoder encoder, String email, String pass, String name, UserRole role) {
        UserAccount u = new UserAccount();
        u.setEmail(email);
        u.setFullName(name);
        u.setPasswordHash(encoder.encode(pass));
        u.setRole(role);
        users.save(u);
    }

    private void seedAccount(AccountRepository accounts, AccountBalanceRepository balances,
                             String id, String customerId, AccountType type, String masked, BigDecimal opening) {
        Account a = new Account();
        a.setId(id);
        a.setCustomerId(customerId);
        a.setAccountType(type);
        a.setAccountNumberMasked(masked);
        a.setCurrency("USD");
        a.setStatus(AccountStatus.ACTIVE);
        accounts.save(a);
        AccountBalance b = new AccountBalance();
        b.setAccountId(id);
        b.setCurrency("USD");
        b.setLedgerBalance(opening);
        b.setAvailableBalance(opening);
        balances.save(b);
    }
}
