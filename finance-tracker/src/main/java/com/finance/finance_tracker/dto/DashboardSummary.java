package com.finance.finance_tracker.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummary(
		BigDecimal totalBalance,
		BigDecimal monthlyIncome,
		BigDecimal monthlyExpenses,
		List<MonthlyIncomeExpense> incomeVsExpenses,
		List<CategoryExpense> expensesByCategory,
		BigDecimal totalBudget,
		BigDecimal remainingBudget,
		List<BudgetComparison> budgetComparisons,
		List<AccountBalance> accounts,
		List<String> alerts
) {
}
