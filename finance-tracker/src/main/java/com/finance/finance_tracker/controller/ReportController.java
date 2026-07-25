package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.dto.RestoreRequest;
import com.finance.finance_tracker.service.FinanceService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
	private final FinanceService financeService;

	public ReportController(FinanceService financeService) {
		this.financeService = financeService;
	}

	@GetMapping("/analytics")
	public Map<String, Object> analytics() {
		return financeService.expenseAnalytics();
	}

	@GetMapping("/income-expense")
	public Map<String, Object> incomeExpense(@RequestParam(required = false) String month) {
		return financeService.monthlyIncomeExpenseReport(month);
	}

	@GetMapping("/year-to-date")
	public Map<String, Object> yearToDate(@RequestParam(required = false) Integer year) {
		return financeService.yearToDateReport(year);
	}

	@GetMapping("/export/transactions.csv")
	public ResponseEntity<String> exportTransactions() {
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=transactions.csv")
				.contentType(MediaType.TEXT_PLAIN)
				.body(financeService.transactionsCsv());
	}

	@GetMapping("/export/monthly-report.csv")
	public ResponseEntity<String> exportMonthlyReport(@RequestParam(required = false) String month) {
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=monthly-report.csv")
				.contentType(MediaType.TEXT_PLAIN)
				.body(financeService.monthlyReportCsv(month));
	}

	@PostMapping(value = "/import/transactions.csv", consumes = MediaType.TEXT_PLAIN_VALUE)
	public Map<String, Integer> importTransactions(@RequestBody String csv) {
		return Map.of("imported", financeService.importTransactions(csv));
	}

	@GetMapping("/backup")
	public Map<String, Object> backup() {
		return financeService.backup();
	}

	@PostMapping("/restore")
	public Map<String, Integer> restore(@RequestBody RestoreRequest request) {
		return financeService.restore(request);
	}
}
