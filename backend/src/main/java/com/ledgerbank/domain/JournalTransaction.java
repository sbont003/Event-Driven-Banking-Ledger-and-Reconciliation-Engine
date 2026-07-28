package com.ledgerbank.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "journal_transactions")
public class JournalTransaction {
    @Id private String id = UUID.randomUUID().toString();
    @Column(unique = true, nullable = false) private String journalId;
    private String businessTransactionId;
    @Enumerated(EnumType.STRING) private TransactionType transactionType;
    private String currency = "USD";
    @Column(precision = 19, scale = 4, nullable = false) private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) private TransactionStatus status = TransactionStatus.POSTED;
    private String reversalOfJournalId;
    private Instant createdAt = Instant.now();
    private Instant postedAt = Instant.now();
    private String createdBy;
    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("entrySequence ASC")
    private List<LedgerEntry> entries = new ArrayList<>();
    public String getId() { return id; }
    public String getJournalId() { return journalId; }
    public void setJournalId(String journalId) { this.journalId = journalId; }
    public String getBusinessTransactionId() { return businessTransactionId; }
    public void setBusinessTransactionId(String businessTransactionId) { this.businessTransactionId = businessTransactionId; }
    public TransactionType getTransactionType() { return transactionType; }
    public void setTransactionType(TransactionType transactionType) { this.transactionType = transactionType; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }
    public String getReversalOfJournalId() { return reversalOfJournalId; }
    public void setReversalOfJournalId(String reversalOfJournalId) { this.reversalOfJournalId = reversalOfJournalId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPostedAt() { return postedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public List<LedgerEntry> getEntries() { return entries; }
}
