package com.ledgerbank.repository;

import com.ledgerbank.domain.JournalTransaction;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalTransactionRepository extends JpaRepository<JournalTransaction, String> {
    Optional<JournalTransaction> findByJournalId(String journalId);
    List<JournalTransaction> findByBusinessTransactionId(String businessTransactionId);
}
