package com.ledgerbank.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {
    @Id private String id = UUID.randomUUID().toString();
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "journal_pk") private JournalTransaction journal;
    private String ledgerAccountId;
    @Enumerated(EnumType.STRING) private EntryDirection direction;
    @Column(precision = 19, scale = 4, nullable = false) private BigDecimal amount;
    private String currency = "USD";
    private int entrySequence;
    private Instant createdAt = Instant.now();
    public String getId() { return id; }
    public JournalTransaction getJournal() { return journal; }
    public void setJournal(JournalTransaction journal) { this.journal = journal; }
    public String getLedgerAccountId() { return ledgerAccountId; }
    public void setLedgerAccountId(String ledgerAccountId) { this.ledgerAccountId = ledgerAccountId; }
    public EntryDirection getDirection() { return direction; }
    public void setDirection(EntryDirection direction) { this.direction = direction; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getEntrySequence() { return entrySequence; }
    public void setEntrySequence(int entrySequence) { this.entrySequence = entrySequence; }
    public Instant getCreatedAt() { return createdAt; }
}
