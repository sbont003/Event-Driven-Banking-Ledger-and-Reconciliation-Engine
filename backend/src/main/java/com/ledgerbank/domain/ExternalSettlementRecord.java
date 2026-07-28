package com.ledgerbank.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "external_settlement_records")
public class ExternalSettlementRecord {
    @Id private String id = UUID.randomUUID().toString();
    private String externalReference;
    private String transactionId;
    @Column(precision = 19, scale = 4) private BigDecimal amount;
    private String currency = "USD";
    private Instant processingDate = Instant.now();
    public String getId() { return id; }
    public String getExternalReference() { return externalReference; }
    public void setExternalReference(String externalReference) { this.externalReference = externalReference; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Instant getProcessingDate() { return processingDate; }
}
