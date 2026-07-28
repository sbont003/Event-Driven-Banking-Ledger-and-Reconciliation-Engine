package com.ledgerbank.repository;

import com.ledgerbank.domain.AccountBalance;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountBalanceRepository extends JpaRepository<AccountBalance, String> {

}
