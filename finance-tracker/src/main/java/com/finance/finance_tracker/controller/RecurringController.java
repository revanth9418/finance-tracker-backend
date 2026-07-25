package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.model.RecurringTransaction;
import com.finance.finance_tracker.repository.RecurringTransactionRepository;
import com.finance.finance_tracker.service.FinanceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recurring")
public class RecurringController {
	private final RecurringTransactionRepository recurringTransactionRepository;
	private final FinanceService financeService;

	public RecurringController(RecurringTransactionRepository recurringTransactionRepository, FinanceService financeService) {
		this.recurringTransactionRepository = recurringTransactionRepository;
		this.financeService = financeService;
	}

	@GetMapping
	public List<RecurringTransaction> list() {
		return recurringTransactionRepository.findAll();
	}

	@PostMapping
	public RecurringTransaction create(@Valid @RequestBody RecurringTransaction recurringTransaction) {
		return recurringTransactionRepository.save(recurringTransaction);
	}

	@PutMapping("/{id}")
	public RecurringTransaction update(@PathVariable Long id, @Valid @RequestBody RecurringTransaction recurringTransaction) {
		recurringTransaction.setId(id);
		return recurringTransactionRepository.save(recurringTransaction);
	}

	@DeleteMapping("/{id}")
	public void delete(@PathVariable Long id) {
		recurringTransactionRepository.deleteById(id);
	}

	@PostMapping("/generate")
	public Map<String, Integer> generate(@RequestParam(required = false) LocalDate date) {
		return Map.of("generated", financeService.generateRecurring(date));
	}
}
