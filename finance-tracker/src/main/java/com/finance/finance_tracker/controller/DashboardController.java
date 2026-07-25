package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.dto.DashboardSummary;
import com.finance.finance_tracker.service.FinanceService;
import org.springframework.web.bind.annotation.GetMapping;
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

	@GetMapping
	public DashboardSummary summary(@RequestParam(required = false) String month) {
		return financeService.dashboard(month);
	}
}
