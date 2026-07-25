package com.finance.finance_tracker.repository;

import com.finance.finance_tracker.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {
}
