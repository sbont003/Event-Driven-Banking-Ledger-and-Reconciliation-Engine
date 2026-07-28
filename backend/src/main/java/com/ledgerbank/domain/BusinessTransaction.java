package com.ledgerbank.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "business_transactions",
       uniqueConstraints = @UniqueConstraint(columnNames = "idempotencyKey"))
public class BusinessTransaction {
    @Id private String id = UUID.randomUUID().toString();
    @Column(nullable = false, unique = true) private String transactionId;
    @Column(nullable = false, unique = true) private String idempotencyKey;
    private String sourceAccountId;
    private String destinationAccountId;
    @Enumerated(EnumType.STRING) private TransactionType transactionType;
    @Column(precision = 19, scale = 4, nullable = false) private BigDecimal amount;
    private String currency = "USD";
    private String reference;
    @Enumerated(EnumType.STRING) private TransactionStatus status = TransactionStatus.INITIATED;
    private String failureReason;
    private String journalId;
    private String reversalOfTransactionId;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();
    public String getId() { return id; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public String getSourceAccountId() { return sourceAccountId; }
    public void setSourceAccountId(String sourceAccountId) { this.sourceAccountId = sourceAccountId; }
    public String getDestinationAccountId() { return destinationAccountId; }
    public void setDestinationAccountId(String destinationAccountId) { this.destinationAccountId = destinationAccountId; }
    public TransactionType getTransactionType() { return transactionType; }
    public void setTransactionType(TransactionType transactionType) { this.transactionType = transactionType; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; this.updatedAt = Instant.now(); }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public String getJournalId() { return journalId; }
    public void setJournalId(String journalId) { this.journalId = journalId; }
    public String getReversalOfTransactionId() { return reversalOfTransactionId; }
    public void setReversalOfTransactionId(String reversalOfTransactionId) { this.reversalOfTransactionId = reversalOfTransactionId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
