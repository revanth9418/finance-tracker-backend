package com.finance.finance_tracker.config;

import com.finance.finance_tracker.model.Account;
import com.finance.finance_tracker.model.AccountType;
import com.finance.finance_tracker.model.AppUser;
import com.finance.finance_tracker.model.BillReminder;
import com.finance.finance_tracker.model.Budget;
import com.finance.finance_tracker.model.Category;
import com.finance.finance_tracker.model.RecurrenceFrequency;
import com.finance.finance_tracker.model.RecurringTransaction;
import com.finance.finance_tracker.model.SavingsGoal;
import com.finance.finance_tracker.model.Transaction;
import com.finance.finance_tracker.model.TransactionType;
import com.finance.finance_tracker.repository.AccountRepository;
import com.finance.finance_tracker.repository.AppUserRepository;
import com.finance.finance_tracker.repository.BillReminderRepository;
import com.finance.finance_tracker.repository.BudgetRepository;
import com.finance.finance_tracker.repository.RecurringTransactionRepository;
import com.finance.finance_tracker.repository.SavingsGoalRepository;
import com.finance.finance_tracker.repository.TransactionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@Component
public class DataInitializer implements CommandLineRunner {
	private static final String DEMO_EMAIL = "demo@gmail.com";
	private static final String DEMO_PASSWORD = "admin";

	private final AccountRepository accountRepository;
	private final TransactionRepository transactionRepository;
	private final BudgetRepository budgetRepository;
	private final SavingsGoalRepository savingsGoalRepository;
	private final BillReminderRepository billReminderRepository;
	private final RecurringTransactionRepository recurringTransactionRepository;
	private final AppUserRepository appUserRepository;
	private final PasswordEncoder passwordEncoder;

	public DataInitializer(
			AccountRepository accountRepository,
			TransactionRepository transactionRepository,
			BudgetRepository budgetRepository,
			SavingsGoalRepository savingsGoalRepository,
			BillReminderRepository billReminderRepository,
			RecurringTransactionRepository recurringTransactionRepository,
			AppUserRepository appUserRepository,
			PasswordEncoder passwordEncoder) {
		this.accountRepository = accountRepository;
		this.transactionRepository = transactionRepository;
		this.budgetRepository = budgetRepository;
		this.savingsGoalRepository = savingsGoalRepository;
		this.billReminderRepository = billReminderRepository;
		this.recurringTransactionRepository = recurringTransactionRepository;
		this.appUserRepository = appUserRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(String... args) {
		seedDemoUser();
		if (accountRepository.count() > 0) {
			return;
		}
		Account checking = new Account();
		checking.setName("Checking");
		checking.setType(AccountType.CHECKING);
		checking.setOpeningBalance(new BigDecimal("1200.00"));
		checking = accountRepository.save(checking);

		Account savings = new Account();
		savings.setName("Savings");
		savings.setType(AccountType.SAVINGS);
		savings.setOpeningBalance(new BigDecimal("3000.00"));
		accountRepository.save(savings);

		addTransaction("Salary", "4200.00", TransactionType.INCOME, Category.SALARY, checking.getId(), LocalDate.now().withDayOfMonth(1));
		addTransaction("Groceries", "240.00", TransactionType.EXPENSE, Category.FOOD, checking.getId(), LocalDate.now().minusDays(3));
		addTransaction("Metro pass", "65.00", TransactionType.EXPENSE, Category.TRANSPORT, checking.getId(), LocalDate.now().minusDays(2));
		addTransaction("Movie night", "45.00", TransactionType.EXPENSE, Category.ENTERTAINMENT, checking.getId(), LocalDate.now().minusDays(1));
		for (int index = 1; index <= 5; index++) {
			addTransaction("Prior month groceries", String.valueOf(180 + (index * 12)), TransactionType.EXPENSE, Category.FOOD, checking.getId(), LocalDate.now().minusMonths(index).withDayOfMonth(8));
			addTransaction("Prior month transport", String.valueOf(50 + (index * 5)), TransactionType.EXPENSE, Category.TRANSPORT, checking.getId(), LocalDate.now().minusMonths(index).withDayOfMonth(12));
		}

		addBudget(Category.FOOD, "600.00");
		addBudget(Category.TRANSPORT, "180.00");
		addBudget(Category.ENTERTAINMENT, "220.00");
		addBudget(Category.UTILITIES, "300.00");
		addBudget(Category.FOOD, "550.00", YearMonth.now().minusMonths(1));
		addBudget(Category.TRANSPORT, "160.00", YearMonth.now().minusMonths(1));

		SavingsGoal goal = new SavingsGoal();
		goal.setName("Emergency fund");
		goal.setTargetAmount(new BigDecimal("10000.00"));
		goal.setCurrentAmount(new BigDecimal("3200.00"));
		goal.setTargetDate(LocalDate.now().plusMonths(10));
		savingsGoalRepository.save(goal);

		BillReminder bill = new BillReminder();
		bill.setName("Internet");
		bill.setAmount(new BigDecimal("79.00"));
		bill.setDueDate(LocalDate.now().plusDays(7));
		bill.setCategory(Category.UTILITIES);
		billReminderRepository.save(bill);

		RecurringTransaction recurring = new RecurringTransaction();
		recurring.setDescription("Gym membership");
		recurring.setAmount(new BigDecimal("39.00"));
		recurring.setType(TransactionType.EXPENSE);
		recurring.setCategory(Category.HEALTHCARE);
		recurring.setFrequency(RecurrenceFrequency.MONTHLY);
		recurring.setNextRunDate(LocalDate.now().plusDays(5));
		recurring.setAccountId(checking.getId());
		recurringTransactionRepository.save(recurring);
	}

	private void seedDemoUser() {
		if (appUserRepository.existsByEmailIgnoreCase(DEMO_EMAIL)) {
			return;
		}
		AppUser demoUser = new AppUser();
		demoUser.setEmail(DEMO_EMAIL);
		demoUser.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
		demoUser.setName("Demo User");
		appUserRepository.save(demoUser);
	}

	private void addTransaction(String description, String amount, TransactionType type, Category category, Long accountId, LocalDate date) {
		Transaction transaction = new Transaction();
		transaction.setDescription(description);
		transaction.setAmount(new BigDecimal(amount));
		transaction.setType(type);
		transaction.setCategory(category);
		transaction.setAccountId(accountId);
		transaction.setTransactionDate(date);
		transactionRepository.save(transaction);
	}

	private void addBudget(Category category, String limit) {
		addBudget(category, limit, YearMonth.now());
	}

	private void addBudget(Category category, String limit, YearMonth month) {
		Budget budget = new Budget();
		budget.setBudgetMonth(month.toString());
		budget.setCategory(category);
		budget.setLimitAmount(new BigDecimal(limit));
		budgetRepository.save(budget);
	}
}
