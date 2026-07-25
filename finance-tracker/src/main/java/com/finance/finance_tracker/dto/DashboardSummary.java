package com.finance.finance_tracker.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardSummary(
		BigDecimal income,
		BigDecimal expenses,
		BigDecimal balance,
		BigDecimal totalBudget,
		BigDecimal remainingBudget,
		List<BudgetComparison> budgetComparisons,
		Map<String, BigDecimal> expensesByCategory,
		Map<String, BigDecimal> monthlySpending,
		List<AccountBalance> accounts,
		List<String> alerts
) {
}
