package com.ledgerbank.repository;

import com.ledgerbank.domain.ReconciliationException;
import java.util.Optional;
import java.util.List;
import com.ledgerbank.domain.ExceptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationExceptionRepository extends JpaRepository<ReconciliationException, String> {
    Optional<ReconciliationException> findByExceptionId(String exceptionId);
    List<ReconciliationException> findByStatusOrderByCreatedAtDesc(ExceptionStatus status);
    List<ReconciliationException> findAllByOrderByCreatedAtDesc();
}
