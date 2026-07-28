package com.ledgerbank.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "account_balances")
public class AccountBalance {
    @Id private String accountId;
    @Column(precision = 19, scale = 4, nullable = false) private BigDecimal ledgerBalance = BigDecimal.ZERO;
    @Column(precision = 19, scale = 4, nullable = false) private BigDecimal availableBalance = BigDecimal.ZERO;
    private String currency = "USD";
    private String lastEntryId;
    private Instant updatedAt = Instant.now();
    @Version private long version;
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public BigDecimal getLedgerBalance() { return ledgerBalance; }
    public void setLedgerBalance(BigDecimal ledgerBalance) { this.ledgerBalance = ledgerBalance; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public void setAvailableBalance(BigDecimal availableBalance) { this.availableBalance = availableBalance; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getLastEntryId() { return lastEntryId; }
    public void setLastEntryId(String lastEntryId) { this.lastEntryId = lastEntryId; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public long getVersion() { return version; }
}
