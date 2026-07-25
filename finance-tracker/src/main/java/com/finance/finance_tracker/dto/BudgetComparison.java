package com.finance.finance_tracker.dto;

import com.finance.finance_tracker.model.BudgetStatus;
import com.finance.finance_tracker.model.Category;

import java.math.BigDecimal;

public record BudgetComparison(
		Category category,
		BigDecimal budgeted,
		BigDecimal spent,
		BigDecimal remaining,
		int percentUsed,
		BudgetStatus status
) {
}
