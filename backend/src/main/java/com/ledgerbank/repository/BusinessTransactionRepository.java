package com.ledgerbank.repository;

import com.ledgerbank.domain.BusinessTransaction;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessTransactionRepository extends JpaRepository<BusinessTransaction, String> {
    Optional<BusinessTransaction> findByTransactionId(String transactionId);
    Optional<BusinessTransaction> findByIdempotencyKey(String idempotencyKey);
    Optional<BusinessTransaction> findByReversalOfTransactionId(String reversalOfTransactionId);
    List<BusinessTransaction> findBySourceAccountIdOrDestinationAccountIdOrderByCreatedAtDesc(String source, String dest);
}
