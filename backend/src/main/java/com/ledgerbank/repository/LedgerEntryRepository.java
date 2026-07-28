package com.ledgerbank.repository;

import com.ledgerbank.domain.LedgerEntry;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, String> {
    List<LedgerEntry> findByLedgerAccountIdOrderByCreatedAtAsc(String ledgerAccountId);
}
