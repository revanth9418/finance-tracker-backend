package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.dto.DashboardSummary;
import com.finance.finance_tracker.service.FinanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
	private final FinanceService financeService;

	public DashboardController(FinanceService financeService) {
		this.financeService = financeService;
	}

	/**
	 * Seeds sample accounts/transactions when the workspace is empty so the
	 * dashboard cards and charts (total balance, monthly income/expenses,
	 * 6-month income vs expenses, expenses by category) have data to show.
	 */
	@PostMapping("/prepare")
	public DashboardSummary prepare(@RequestParam(required = false) String month) {
		return financeService.prepareDashboard(month);
	}

	/**
	 * Returns every value needed by the Dashboard overview UI:
	 * totalBalance, monthlyIncome, monthlyExpenses, incomeVsExpenses (6 months),
	 * and expensesByCategory for the selected month.
	 */
	@GetMapping
	public DashboardSummary summary(@RequestParam(required = false) String month) {
		return financeService.dashboard(month);
	}
}
