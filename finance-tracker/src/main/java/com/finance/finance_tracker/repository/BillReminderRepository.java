package com.finance.finance_tracker.repository;

import com.finance.finance_tracker.model.BillReminder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BillReminderRepository extends JpaRepository<BillReminder, Long> {
	List<BillReminder> findByDueDateBetween(LocalDate start, LocalDate end);
}