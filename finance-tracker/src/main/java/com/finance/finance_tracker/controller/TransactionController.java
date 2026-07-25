package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.model.Category;
import com.finance.finance_tracker.model.Transaction;
import com.finance.finance_tracker.model.TransactionType;
import com.finance.finance_tracker.repository.TransactionRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
	private final TransactionRepository transactionRepository;
	private final FinanceService financeService;

	public TransactionController(TransactionRepository transactionRepository, FinanceService financeService) {
		this.transactionRepository = transactionRepository;
		this.financeService = financeService;
	}

	@GetMapping
	public List<Transaction> list(
			@RequestParam(required = false) LocalDate start,
			@RequestParam(required = false) LocalDate end,
			@RequestParam(required = false) Category category,
			@RequestParam(required = false) TransactionType type,
			@RequestParam(required = false) String query,
			@RequestParam(required = false) BigDecimal minAmount,
			@RequestParam(required = false) BigDecimal maxAmount,
			@RequestParam(required = false) String sort) {
		return financeService.searchTransactions(start, end, category, type, query, minAmount, maxAmount, sort);
	}

	@PostMapping
	public Transaction create(@Valid @RequestBody Transaction transaction) {
		return financeService.saveTransaction(transaction);
	}

	@PutMapping("/{id}")
	public Transaction update(@PathVariable Long id, @Valid @RequestBody Transaction transaction) {
		return financeService.updateTransaction(id, transaction);
	}

	@DeleteMapping("/{id}")
	public void delete(@PathVariable Long id) {
		transactionRepository.deleteById(id);
	}
}
