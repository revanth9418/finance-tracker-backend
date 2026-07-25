package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.model.SavingsGoal;
import com.finance.finance_tracker.repository.SavingsGoalRepository;
import com.finance.finance_tracker.service.FinanceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/goals")
public class GoalController {
	private final SavingsGoalRepository savingsGoalRepository;
	private final FinanceService financeService;

	public GoalController(SavingsGoalRepository savingsGoalRepository, FinanceService financeService) {
		this.savingsGoalRepository = savingsGoalRepository;
		this.financeService = financeService;
	}

	@GetMapping
	public List<Map<String, Object>> list() {
		return savingsGoalRepository.findAll().stream()
				.map(goal -> Map.of("goal", goal, "progress", financeService.goalProgress(goal)))
				.toList();
	}

	@PostMapping
	public SavingsGoal create(@Valid @RequestBody SavingsGoal goal) {
		return savingsGoalRepository.save(goal);
	}

	@PutMapping("/{id}")
	public SavingsGoal update(@PathVariable Long id, @Valid @RequestBody SavingsGoal goal) {
		SavingsGoal existing = savingsGoalRepository.findById(id).orElseThrow();
		existing.setName(goal.getName());
		existing.setTargetAmount(goal.getTargetAmount());
		existing.setCurrentAmount(goal.getCurrentAmount());
		existing.setTargetDate(goal.getTargetDate());
		return savingsGoalRepository.save(existing);
	}

	@DeleteMapping("/{id}")
	public void delete(@PathVariable Long id) {
		savingsGoalRepository.deleteById(id);
	}
}
