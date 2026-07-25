package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.dto.AccountBalance;
import com.finance.finance_tracker.dto.TransferRequest;
import com.finance.finance_tracker.model.Account;
import com.finance.finance_tracker.model.Transaction;
import com.finance.finance_tracker.repository.AccountRepository;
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
@RequestMapping("/api/accounts")
public class AccountController {
	private final AccountRepository accountRepository;
	private final FinanceService financeService;

	public AccountController(AccountRepository accountRepository, FinanceService financeService) {
		this.accountRepository = accountRepository;
		this.financeService = financeService;
	}

	@GetMapping
	public List<Account> list() {
		return accountRepository.findAll();
	}

	@GetMapping("/balances")
	public List<AccountBalance> balances() {
		return financeService.accountBalances();
	}

	@PostMapping
	public Account create(@Valid @RequestBody Account account) {
		return accountRepository.save(account);
	}

	@PutMapping("/{id}")
	public Account update(@PathVariable Long id, @Valid @RequestBody Account account) {
		Account existing = accountRepository.findById(id).orElseThrow();
		existing.setName(account.getName());
		existing.setType(account.getType());
		existing.setOpeningBalance(account.getOpeningBalance());
		return accountRepository.save(existing);
	}

	@DeleteMapping("/{id}")
	public void delete(@PathVariable Long id) {
		accountRepository.deleteById(id);
	}

	@PostMapping("/transfer")
	public List<Transaction> transfer(@Valid @RequestBody TransferRequest request) {
		return financeService.createTransfer(request);
	}
}
