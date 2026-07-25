package com.finance.finance_tracker.repository;

import com.finance.finance_tracker.model.Budget;
import com.finance.finance_tracker.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
	List<Budget> findByBudgetMonth(String budgetMonth);
	Optional<Budget> findByBudgetMonthAndCategory(String budgetMonth, Category category);
}
