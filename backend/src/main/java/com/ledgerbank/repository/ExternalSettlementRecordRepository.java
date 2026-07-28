package com.ledgerbank.repository;

import com.ledgerbank.domain.ExternalSettlementRecord;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalSettlementRecordRepository extends JpaRepository<ExternalSettlementRecord, String> {
    Optional<ExternalSettlementRecord> findByTransactionId(String transactionId);
    List<ExternalSettlementRecord> findAll();
}
