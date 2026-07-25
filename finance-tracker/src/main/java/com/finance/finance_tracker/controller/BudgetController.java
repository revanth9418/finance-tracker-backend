package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.dto.BudgetComparison;
import com.finance.finance_tracker.model.Budget;
import com.finance.finance_tracker.model.BudgetTemplate;
import com.finance.finance_tracker.repository.BudgetRepository;
import com.finance.finance_tracker.repository.BudgetTemplateRepository;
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

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {
	private final BudgetRepository budgetRepository;
	private final BudgetTemplateRepository budgetTemplateRepository;
	private final FinanceService financeService;

	public BudgetController(BudgetRepository budgetRepository, BudgetTemplateRepository budgetTemplateRepository, FinanceService financeService) {
		this.budgetRepository = budgetRepository;
		this.budgetTemplateRepository = budgetTemplateRepository;
		this.financeService = financeService;
	}

	@GetMapping
	public List<Budget> list(@RequestParam(required = false) String month) {
		return budgetRepository.findByBudgetMonth(month == null || month.isBlank() ? YearMonth.now().toString() : month);
	}

	@PostMapping
	public Budget create(@Valid @RequestBody Budget budget) {
		return financeService.saveBudget(budget);
	}

	@PutMapping("/{id}")
	public Budget update(@PathVariable Long id, @Valid @RequestBody Budget budget) {
		return financeService.updateBudget(id, budget);
	}

	@DeleteMapping("/{id}")
	public void delete(@PathVariable Long id) {
		budgetRepository.deleteById(id);
	}

	@GetMapping("/comparison")
	public List<BudgetComparison> comparison(@RequestParam(required = false) String month) {
		return financeService.budgetComparison(month);
	}

	@PostMapping("/copy-previous")
	public List<Budget> copyPrevious(@RequestParam String month) {
		return financeService.copyPreviousBudget(month);
	}

	@GetMapping("/templates")
	public List<BudgetTemplate> templates() {
		return budgetTemplateRepository.findAll();
	}

	@PostMapping("/templates")
	public List<BudgetTemplate> saveTemplate(@RequestParam String name, @RequestParam(required = false) String month) {
		return financeService.saveTemplate(name, month);
	}

	@PostMapping("/templates/apply")
	public List<Budget> applyTemplate(@RequestParam String name, @RequestParam(required = false) String month) {
		return financeService.applyTemplate(name, month);
	}
}
