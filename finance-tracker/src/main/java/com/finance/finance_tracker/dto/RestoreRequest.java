package com.finance.finance_tracker.dto;

import com.finance.finance_tracker.model.Account;
import com.finance.finance_tracker.model.BillReminder;
import com.finance.finance_tracker.model.Budget;
import com.finance.finance_tracker.model.BudgetTemplate;
import com.finance.finance_tracker.model.RecurringTransaction;
import com.finance.finance_tracker.model.SavingsGoal;
import com.finance.finance_tracker.model.Transaction;

import java.util.List;

public record RestoreRequest(
		List<Transaction> transactions,
		List<Budget> budgets,
		List<Account> accounts,
		List<SavingsGoal> goals,
		List<RecurringTransaction> recurring,
		List<BillReminder> bills,
		List<BudgetTemplate> templates
) {
}
