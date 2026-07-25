package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.model.BillReminder;
import com.finance.finance_tracker.model.BillStatus;
import com.finance.finance_tracker.repository.BillReminderRepository;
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

@RestController
@RequestMapping("/api/bills")
public class BillController {
	private final BillReminderRepository billReminderRepository;
	private final FinanceService financeService;

	public BillController(BillReminderRepository billReminderRepository, FinanceService financeService) {
		this.billReminderRepository = billReminderRepository;
		this.financeService = financeService;
	}

	@GetMapping
	public List<BillReminder> list() {
		return billReminderRepository.findAll();
	}

	@GetMapping("/upcoming")
	public List<BillReminder> upcoming() {
		return financeService.upcomingBills();
	}

	@PostMapping
	public BillReminder create(@Valid @RequestBody BillReminder billReminder) {
		return billReminderRepository.save(billReminder);
	}

	@PutMapping("/{id}")
	public BillReminder update(@PathVariable Long id, @Valid @RequestBody BillReminder billReminder) {
		billReminder.setId(id);
		return billReminderRepository.save(billReminder);
	}

	@PostMapping("/{id}/paid")
	public BillReminder markPaid(@PathVariable Long id) {
		BillReminder bill = billReminderRepository.findById(id).orElseThrow();
		bill.setStatus(BillStatus.PAID);
		return billReminderRepository.save(bill);
	}

	@DeleteMapping("/{id}")
	public void delete(@PathVariable Long id) {
		billReminderRepository.deleteById(id);
	}
}
