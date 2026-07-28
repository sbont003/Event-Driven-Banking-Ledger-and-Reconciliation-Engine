package com.ledgerbank.repository;

import com.ledgerbank.domain.Account;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, String> {
    List<Account> findAll();
}
