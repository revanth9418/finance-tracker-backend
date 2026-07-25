package com.finance.finance_tracker.service;

import com.finance.finance_tracker.dto.AccountBalance;
import com.finance.finance_tracker.dto.BudgetComparison;
import com.finance.finance_tracker.dto.CategoryExpense;
import com.finance.finance_tracker.dto.DashboardSummary;
import com.finance.finance_tracker.dto.MonthlyIncomeExpense;
import com.finance.finance_tracker.dto.RestoreRequest;
import com.finance.finance_tracker.dto.TransferRequest;
import com.finance.finance_tracker.model.Account;
import com.finance.finance_tracker.model.AccountType;
import com.finance.finance_tracker.model.BillReminder;
import com.finance.finance_tracker.model.BillStatus;
import com.finance.finance_tracker.model.Budget;
import com.finance.finance_tracker.model.BudgetStatus;
import com.finance.finance_tracker.model.BudgetTemplate;
import com.finance.finance_tracker.model.Category;
import com.finance.finance_tracker.model.RecurrenceFrequency;
import com.finance.finance_tracker.model.RecurringTransaction;
import com.finance.finance_tracker.model.SavingsGoal;
import com.finance.finance_tracker.model.Transaction;
import com.finance.finance_tracker.model.TransactionType;
import com.finance.finance_tracker.repository.AccountRepository;
import com.finance.finance_tracker.repository.BillReminderRepository;
import com.finance.finance_tracker.repository.BudgetRepository;
import com.finance.finance_tracker.repository.BudgetTemplateRepository;
import com.finance.finance_tracker.repository.RecurringTransactionRepository;
import com.finance.finance_tracker.repository.SavingsGoalRepository;
import com.finance.finance_tracker.repository.TransactionRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FinanceService {
	private final TransactionRepository transactionRepository;
	private final BudgetRepository budgetRepository;
	private final BudgetTemplateRepository budgetTemplateRepository;
	private final AccountRepository accountRepository;
	private final SavingsGoalRepository savingsGoalRepository;
	private final RecurringTransactionRepository recurringTransactionRepository;
	private final BillReminderRepository billReminderRepository;

	public FinanceService(
			TransactionRepository transactionRepository,
			BudgetRepository budgetRepository,
			BudgetTemplateRepository budgetTemplateRepository,
			AccountRepository accountRepository,
			SavingsGoalRepository savingsGoalRepository,
			RecurringTransactionRepository recurringTransactionRepository,
			BillReminderRepository billReminderRepository) {
		this.transactionRepository = transactionRepository;
		this.budgetRepository = budgetRepository;
		this.budgetTemplateRepository = budgetTemplateRepository;
		this.accountRepository = accountRepository;
		this.savingsGoalRepository = savingsGoalRepository;
		this.recurringTransactionRepository = recurringTransactionRepository;
		this.billReminderRepository = billReminderRepository;
	}

	public List<Transaction> searchTransactions(LocalDate start, LocalDate end, Category category, TransactionType type, String query, BigDecimal minAmount, BigDecimal maxAmount, String sort) {
		LocalDate from = start == null ? LocalDate.of(1970, 1, 1) : start;
		LocalDate to = end == null ? LocalDate.now().plusYears(20) : end;
		List<Transaction> transactions = new ArrayList<>(transactionRepository.findByTransactionDateBetween(from, to));
		return transactions.stream()
				.filter(transaction -> category == null || transaction.getCategory() == category)
				.filter(transaction -> type == null || transaction.getType() == type)
				.filter(transaction -> minAmount == null || transaction.getAmount().compareTo(minAmount) >= 0)
				.filter(transaction -> maxAmount == null || transaction.getAmount().compareTo(maxAmount) <= 0)
				.filter(transaction -> query == null || transaction.getDescription().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
				.sorted(transactionComparator(sort))
				.toList();
	}

	@Transactional
	public Transaction saveTransaction(Transaction transaction) {
		normalizeTransaction(transaction);
		Transaction saved = transactionRepository.save(transaction);
		if (saved.isRecurring()) {
			createRecurringTemplate(saved);
		}
		return saved;
	}

	@Transactional
	public Transaction updateTransaction(Long id, Transaction transaction) {
		Transaction existing = transactionRepository.findById(id).orElseThrow();
		boolean wasRecurring = existing.isRecurring();
		existing.setTransactionDate(transaction.getTransactionDate());
		existing.setAmount(transaction.getAmount());
		existing.setDescription(transaction.getDescription());
		existing.setType(transaction.getType());
		existing.setCategory(transaction.getCategory());
		existing.setAccountId(transaction.getAccountId());
		existing.setRecurring(transaction.isRecurring());
		existing.setRecurrenceFrequency(transaction.getRecurrenceFrequency());
		normalizeTransaction(existing);
		Transaction saved = transactionRepository.save(existing);
		if (saved.isRecurring() && !wasRecurring) {
			createRecurringTemplate(saved);
		}
		return saved;
	}

	@Transactional
	public Budget saveBudget(Budget budget) {
		normalizeBudget(budget);
		return upsertBudget(budget.getBudgetMonth(), budget.getCategory(), budget.getLimitAmount());
	}

	@Transactional
	public Budget updateBudget(Long id, Budget budget) {
		Budget existing = budgetRepository.findById(id).orElseThrow();
		existing.setCategory(budget.getCategory());
		existing.setLimitAmount(budget.getLimitAmount());
		existing.setBudgetMonth(budget.getBudgetMonth());
		normalizeBudget(existing);
		Budget matchingBudget = budgetRepository.findByBudgetMonthAndCategory(existing.getBudgetMonth(), existing.getCategory()).orElse(null);
		if (matchingBudget != null && !Objects.equals(matchingBudget.getId(), id)) {
			matchingBudget.setLimitAmount(existing.getLimitAmount());
			budgetRepository.delete(existing);
			return budgetRepository.save(matchingBudget);
		}
		return budgetRepository.save(existing);
	}

	@Transactional
	public List<Transaction> createTransfer(TransferRequest request) {
		LocalDate date = request.transferDate() == null ? LocalDate.now() : request.transferDate();
		String description = request.description() == null || request.description().isBlank() ? "Account transfer" : request.description();
		if (Objects.equals(request.fromAccountId(), request.toAccountId())) {
			throw new IllegalArgumentException("Transfer accounts must be different");
		}
		accountRepository.findById(request.fromAccountId()).orElseThrow();
		accountRepository.findById(request.toAccountId()).orElseThrow();

		Transaction out = new Transaction();
		out.setTransactionDate(date);
		out.setAmount(request.amount());
		out.setDescription(description + " out");
		out.setType(TransactionType.EXPENSE);
		out.setCategory(Category.OTHER);
		out.setAccountId(request.fromAccountId());

		Transaction in = new Transaction();
		in.setTransactionDate(date);
		in.setAmount(request.amount());
		in.setDescription(description + " in");
		in.setType(TransactionType.INCOME);
		in.setCategory(Category.OTHER);
		in.setAccountId(request.toAccountId());

		return List.of(transactionRepository.save(out), transactionRepository.save(in));
	}

	@Transactional
	public DashboardSummary prepareDashboard(String month) {
		seedDashboardSampleDataIfEmpty();
		return dashboard(month);
	}

	public DashboardSummary dashboard(String month) {
		YearMonth targetMonth = month == null || month.isBlank() ? YearMonth.now() : YearMonth.parse(month);
		LocalDate start = targetMonth.atDay(1);
		LocalDate end = targetMonth.atEndOfMonth();
		List<Transaction> monthly = transactionRepository.findByTransactionDateBetween(start, end);
		BigDecimal monthlyIncome = sum(monthly, TransactionType.INCOME);
		BigDecimal monthlyExpenses = sum(monthly, TransactionType.EXPENSE);
		List<BudgetComparison> comparisons = budgetComparison(targetMonth.toString());
		BigDecimal totalBudget = comparisons.stream().map(BudgetComparison::budgeted).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal remainingBudget = totalBudget.subtract(monthlyExpenses);
		List<AccountBalance> accounts = accountBalances();
		BigDecimal totalBalance = accounts.stream()
				.map(AccountBalance::balance)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		List<String> alerts = new ArrayList<>(budgetAlerts(comparisons, targetMonth));
		alerts.addAll(billAlerts());
		return new DashboardSummary(
				totalBalance,
				monthlyIncome,
				monthlyExpenses,
				incomeVsExpensesTrend(targetMonth),
				categoryExpenses(monthly),
				totalBudget,
				remainingBudget,
				comparisons,
				accounts,
				alerts
		);
	}

	public List<BudgetComparison> budgetComparison(String month) {
		String targetMonth = month == null || month.isBlank() ? YearMonth.now().toString() : month;
		YearMonth yearMonth = YearMonth.parse(targetMonth);
		List<Transaction> transactions = transactionRepository.findByTransactionDateBetween(yearMonth.atDay(1), yearMonth.atEndOfMonth());
		Map<Category, BigDecimal> spentByCategory = transactions.stream()
				.filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
				.collect(Collectors.groupingBy(Transaction::getCategory, LinkedHashMap::new, Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));

		Map<Category, Budget> budgetsByCategory = budgetRepository.findByBudgetMonth(targetMonth).stream()
				.collect(Collectors.toMap(Budget::getCategory, budget -> budget, (left, right) -> right, LinkedHashMap::new));
		Set<Category> categories = new LinkedHashSet<>(budgetsByCategory.keySet());
		categories.addAll(spentByCategory.keySet());

		return categories.stream()
				.sorted(Comparator.comparing(Category::name))
				.map(category -> {
					Budget budget = budgetsByCategory.get(category);
					BigDecimal budgeted = budget == null ? BigDecimal.ZERO : budget.getLimitAmount();
					return comparisonFor(category, budgeted, spentByCategory.getOrDefault(category, BigDecimal.ZERO));
				})
				.toList();
	}

	@Transactional
	public List<Budget> copyPreviousBudget(String targetMonth) {
		YearMonth target = YearMonth.parse(targetMonth);
		List<Budget> previous = budgetRepository.findByBudgetMonth(target.minusMonths(1).toString());
		List<Budget> copied = new ArrayList<>();
		for (Budget old : previous) {
			copied.add(upsertBudget(target.toString(), old.getCategory(), old.getLimitAmount()));
		}
		return copied;
	}

	@Transactional
	public List<BudgetTemplate> saveTemplate(String name, String month) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Template name is required");
		}
		String sourceMonth = month == null || month.isBlank() ? YearMonth.now().toString() : month;
		budgetTemplateRepository.deleteByTemplateName(name);
		List<BudgetTemplate> templates = budgetRepository.findByBudgetMonth(sourceMonth).stream().map(budget -> {
			BudgetTemplate template = new BudgetTemplate();
			template.setTemplateName(name);
			template.setCategory(budget.getCategory());
			template.setLimitAmount(budget.getLimitAmount());
			return template;
		}).toList();
		return budgetTemplateRepository.saveAll(templates);
	}

	@Transactional
	public List<Budget> applyTemplate(String name, String month) {
		String targetMonth = month == null || month.isBlank() ? YearMonth.now().toString() : month;
		List<Budget> budgets = new ArrayList<>();
		for (BudgetTemplate template : budgetTemplateRepository.findByTemplateName(name)) {
			budgets.add(upsertBudget(targetMonth, template.getCategory(), template.getLimitAmount()));
		}
		return budgets;
	}

	@Transactional
	public int generateRecurring(LocalDate runDate) {
		LocalDate date = runDate == null ? LocalDate.now() : runDate;
		List<RecurringTransaction> due = recurringTransactionRepository.findByActiveTrueAndNextRunDateLessThanEqual(date);
		int generated = 0;
		for (RecurringTransaction recurring : due) {
			while (recurring.isActive() && !recurring.getNextRunDate().isAfter(date)) {
				Transaction transaction = transactionFromRecurring(recurring);
				transactionRepository.save(transaction);
				recurring.setNextRunDate(nextRun(recurring));
				generated++;
			}
		}
		recurringTransactionRepository.saveAll(due);
		return generated;
	}

	public List<AccountBalance> accountBalances() {
		List<Transaction> all = transactionRepository.findAll();
		return accountRepository.findAll().stream()
				.map(account -> new AccountBalance(account, account.getOpeningBalance().add(netForAccount(account.getId(), all))))
				.toList();
	}

	public Map<String, BigDecimal> monthlySpendingTrend() {
		YearMonth current = YearMonth.now();
		Map<String, BigDecimal> trend = new LinkedHashMap<>();
		for (int index = 5; index >= 0; index--) {
			YearMonth month = current.minusMonths(index);
			BigDecimal spent = sum(transactionRepository.findByTransactionDateBetween(month.atDay(1), month.atEndOfMonth()), TransactionType.EXPENSE);
			trend.put(month.toString(), spent);
		}
		return trend;
	}

	public List<MonthlyIncomeExpense> incomeVsExpensesTrend(YearMonth endMonth) {
		YearMonth current = endMonth == null ? YearMonth.now() : endMonth;
		List<MonthlyIncomeExpense> trend = new ArrayList<>();
		for (int index = 5; index >= 0; index--) {
			YearMonth month = current.minusMonths(index);
			List<Transaction> transactions = transactionRepository.findByTransactionDateBetween(month.atDay(1), month.atEndOfMonth());
			trend.add(new MonthlyIncomeExpense(
					month.toString(),
					sum(transactions, TransactionType.INCOME),
					sum(transactions, TransactionType.EXPENSE)
			));
		}
		return trend;
	}

	public Map<String, Object> monthlyIncomeExpenseReport(String month) {
		YearMonth targetMonth = month == null || month.isBlank() ? YearMonth.now() : YearMonth.parse(month);
		List<Transaction> transactions = transactionRepository.findByTransactionDateBetween(targetMonth.atDay(1), targetMonth.atEndOfMonth());
		BigDecimal income = sum(transactions, TransactionType.INCOME);
		BigDecimal expenses = sum(transactions, TransactionType.EXPENSE);
		return Map.of(
				"month", targetMonth.toString(),
				"income", income,
				"expenses", expenses,
				"balance", income.subtract(expenses),
				"categorySpend", expenseBreakdown(transactions),
				"budgetComparisons", budgetComparison(targetMonth.toString())
		);
	}

	public Map<String, Object> yearToDateReport(Integer year) {
		YearMonth current = YearMonth.now();
		int targetYear = year == null ? current.getYear() : year;
		int lastMonth = targetYear == current.getYear() ? current.getMonthValue() : 12;
		List<Map<String, Object>> months = new ArrayList<>();
		BigDecimal totalIncome = BigDecimal.ZERO;
		BigDecimal totalExpenses = BigDecimal.ZERO;

		for (int monthNumber = 1; monthNumber <= lastMonth; monthNumber++) {
			YearMonth month = YearMonth.of(targetYear, monthNumber);
			List<Transaction> transactions = transactionRepository.findByTransactionDateBetween(month.atDay(1), month.atEndOfMonth());
			BigDecimal income = sum(transactions, TransactionType.INCOME);
			BigDecimal expenses = sum(transactions, TransactionType.EXPENSE);
			totalIncome = totalIncome.add(income);
			totalExpenses = totalExpenses.add(expenses);
			months.add(Map.of(
					"month", month.toString(),
					"income", income,
					"expenses", expenses,
					"balance", income.subtract(expenses)
			));
		}

		return Map.of(
				"year", targetYear,
				"totalIncome", totalIncome,
				"totalExpenses", totalExpenses,
				"net", totalIncome.subtract(totalExpenses),
				"months", months
		);
	}

	public Map<String, Object> expenseAnalytics() {
		YearMonth current = YearMonth.now();
		Map<String, Map<String, BigDecimal>> categoryTrend = new LinkedHashMap<>();
		Map<String, BigDecimal> totalByCategory = new LinkedHashMap<>();

		for (int index = 5; index >= 0; index--) {
			YearMonth month = current.minusMonths(index);
			List<Transaction> monthly = transactionRepository.findByTransactionDateBetween(month.atDay(1), month.atEndOfMonth());
			Map<String, BigDecimal> breakdown = expenseBreakdown(monthly);
			breakdown.forEach((category, amount) -> {
				categoryTrend.computeIfAbsent(category, key -> new LinkedHashMap<>()).put(month.toString(), amount);
				totalByCategory.merge(category, amount, BigDecimal::add);
			});
		}

		String topCategory = totalByCategory.entrySet().stream()
				.max(Map.Entry.comparingByValue())
				.map(Map.Entry::getKey)
				.orElse("NONE");
		BigDecimal sixMonthSpend = totalByCategory.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal averageMonthlySpend = sixMonthSpend.divide(BigDecimal.valueOf(6), 2, RoundingMode.HALF_UP);
		BigDecimal currentMonthSpend = monthlySpendingTrend().getOrDefault(current.toString(), BigDecimal.ZERO);
		List<String> insights = new ArrayList<>();
		if (sixMonthSpend.compareTo(BigDecimal.ZERO) == 0) {
			insights.add("No expense activity has been recorded in the last six months.");
		} else {
			insights.add("Highest spend category over the last six months: " + topCategory + ".");
			insights.add(currentMonthSpend.compareTo(averageMonthlySpend) > 0
					? "Current month spending is above the six-month average."
					: "Current month spending is at or below the six-month average.");
		}

		return Map.of(
				"monthlySpending", monthlySpendingTrend(),
				"categoryTrend", categoryTrend,
				"totalByCategory", totalByCategory,
				"topCategory", topCategory,
				"averageMonthlySpend", averageMonthlySpend,
				"insights", insights
		);
	}

	public String transactionsCsv() {
		StringBuilder csv = new StringBuilder("date,type,category,amount,description,accountId\n");
		transactionRepository.findAll().stream()
				.sorted(Comparator.comparing(Transaction::getTransactionDate).reversed())
				.forEach(transaction -> csv.append(transaction.getTransactionDate()).append(',')
						.append(transaction.getType()).append(',')
						.append(transaction.getCategory()).append(',')
						.append(transaction.getAmount()).append(',')
						.append(escapeCsv(transaction.getDescription())).append(',')
						.append(transaction.getAccountId() == null ? "" : transaction.getAccountId()).append('\n'));
		return csv.toString();
	}

	public String monthlyReportCsv(String month) {
		YearMonth targetMonth = month == null || month.isBlank() ? YearMonth.now() : YearMonth.parse(month);
		Map<String, Object> report = monthlyIncomeExpenseReport(targetMonth.toString());
		StringBuilder csv = new StringBuilder("section,name,value\n");
		csv.append("summary,month,").append(targetMonth).append('\n');
		csv.append("summary,income,").append(report.get("income")).append('\n');
		csv.append("summary,expenses,").append(report.get("expenses")).append('\n');
		csv.append("summary,balance,").append(report.get("balance")).append('\n');
		for (BudgetComparison comparison : budgetComparison(targetMonth.toString())) {
			csv.append("budget,").append(comparison.category()).append(',')
					.append(comparison.spent()).append(" spent of ")
					.append(comparison.budgeted()).append(" budget (")
					.append(comparison.percentUsed()).append("%)\n");
		}
		return csv.toString();
	}

	@Transactional
	public int importTransactions(String csv) {
		String[] lines = csv.split("\\R");
		int imported = 0;
		for (int i = 1; i < lines.length; i++) {
			if (lines[i].isBlank()) {
				continue;
			}
			List<String> parts = parseCsvLine(lines[i]);
			if (parts.size() < 5) {
				continue;
			}
			Transaction transaction = new Transaction();
			transaction.setTransactionDate(LocalDate.parse(parts.get(0).trim()));
			transaction.setType(TransactionType.valueOf(normalizeEnum(parts.get(1))));
			transaction.setCategory(Category.valueOf(normalizeEnum(parts.get(2))));
			transaction.setAmount(new BigDecimal(parts.get(3).trim()));
			transaction.setDescription(parts.get(4).trim());
			if (parts.size() > 5 && !parts.get(5).isBlank()) {
				transaction.setAccountId(Long.parseLong(parts.get(5).trim()));
			}
			saveTransaction(transaction);
			imported++;
		}
		return imported;
	}

	public Map<String, Object> backup() {
		return Map.of(
				"transactions", transactionRepository.findAll(),
				"budgets", budgetRepository.findAll(),
				"accounts", accountRepository.findAll(),
				"goals", savingsGoalRepository.findAll(),
				"recurring", recurringTransactionRepository.findAll(),
				"bills", billReminderRepository.findAll(),
				"templates", budgetTemplateRepository.findAll()
		);
	}

	@Transactional
	public Map<String, Integer> restore(RestoreRequest request) {
		transactionRepository.deleteAll();
		budgetRepository.deleteAll();
		budgetTemplateRepository.deleteAll();
		recurringTransactionRepository.deleteAll();
		billReminderRepository.deleteAll();
		savingsGoalRepository.deleteAll();
		accountRepository.deleteAll();

		accountRepository.saveAll(safeList(request.accounts()));
		budgetRepository.saveAll(safeList(request.budgets()));
		budgetTemplateRepository.saveAll(safeList(request.templates()));
		recurringTransactionRepository.saveAll(safeList(request.recurring()));
		billReminderRepository.saveAll(safeList(request.bills()));
		savingsGoalRepository.saveAll(safeList(request.goals()));
		transactionRepository.saveAll(safeList(request.transactions()));

		return Map.of(
				"accounts", safeList(request.accounts()).size(),
				"budgets", safeList(request.budgets()).size(),
				"transactions", safeList(request.transactions()).size(),
				"goals", safeList(request.goals()).size(),
				"recurring", safeList(request.recurring()).size(),
				"bills", safeList(request.bills()).size(),
				"templates", safeList(request.templates()).size()
		);
	}

	public List<BillReminder> upcomingBills() {
		return billReminderRepository.findByDueDateBetween(LocalDate.now(), LocalDate.now().plusDays(30)).stream()
				.filter(bill -> bill.getStatus() == BillStatus.PENDING)
				.sorted(Comparator.comparing(BillReminder::getDueDate))
				.toList();
	}

	public double goalProgress(SavingsGoal goal) {
		if (goal.getTargetAmount().compareTo(BigDecimal.ZERO) == 0) {
			return 0;
		}
		return goal.getCurrentAmount().multiply(BigDecimal.valueOf(100)).divide(goal.getTargetAmount(), 0, RoundingMode.HALF_UP).doubleValue();
	}

	private Comparator<Transaction> transactionComparator(String sort) {
		return switch (sort == null ? "date" : sort) {
			case "amount" -> Comparator.comparing(Transaction::getAmount).reversed();
			case "category" -> Comparator.comparing(Transaction::getCategory);
			default -> Comparator.comparing(Transaction::getTransactionDate).reversed();
		};
	}

	private BudgetComparison comparisonFor(Category category, BigDecimal budgeted, BigDecimal spent) {
		BigDecimal remaining = budgeted.subtract(spent);
		int percent = budgeted.compareTo(BigDecimal.ZERO) == 0
				? (spent.compareTo(BigDecimal.ZERO) > 0 ? 100 : 0)
				: spent.multiply(BigDecimal.valueOf(100)).divide(budgeted, 0, RoundingMode.HALF_UP).intValue();
		BudgetStatus status = percent >= 100 ? BudgetStatus.OVER : percent >= 80 ? BudgetStatus.WATCH : BudgetStatus.GOOD;
		return new BudgetComparison(category, budgeted, spent, remaining, percent, status);
	}

	private List<String> budgetAlerts(List<BudgetComparison> comparisons, YearMonth targetMonth) {
		List<String> alerts = new ArrayList<>(comparisons.stream()
				.filter(comparison -> comparison.status() != BudgetStatus.GOOD)
				.map(comparison -> comparison.category() + " is " + comparison.percentUsed() + "% of budget")
				.toList());
		if (comparisons.isEmpty()) {
			alerts.add("No budgets are set for " + targetMonth + ".");
		}
		if (targetMonth.equals(YearMonth.now()) && LocalDate.now().getDayOfMonth() <= 3) {
			alerts.add("New month: review budgets or copy/apply a monthly template.");
		}
		return alerts;
	}

	private List<String> billAlerts() {
		return upcomingBills().stream()
				.limit(3)
				.map(bill -> bill.getName() + " is due on " + bill.getDueDate())
				.toList();
	}

	private Budget upsertBudget(String budgetMonth, Category category, BigDecimal limitAmount) {
		Budget budget = budgetRepository.findByBudgetMonthAndCategory(budgetMonth, category).orElseGet(Budget::new);
		budget.setBudgetMonth(budgetMonth);
		budget.setCategory(category);
		budget.setLimitAmount(limitAmount);
		return budgetRepository.save(budget);
	}

	private void normalizeBudget(Budget budget) {
		if (budget.getBudgetMonth() == null || budget.getBudgetMonth().isBlank()) {
			budget.setBudgetMonth(YearMonth.now().toString());
		}
	}

	private void normalizeTransaction(Transaction transaction) {
		if (transaction.getTransactionDate() == null) {
			transaction.setTransactionDate(LocalDate.now());
		}
		if (transaction.getCategory() == null) {
			transaction.setCategory(Category.OTHER);
		}
		if (transaction.getRecurrenceFrequency() == null) {
			transaction.setRecurrenceFrequency(RecurrenceFrequency.MONTHLY);
		}
		if (transaction.getAccountId() != null) {
			accountRepository.findById(transaction.getAccountId()).orElseThrow();
		}
	}

	private void createRecurringTemplate(Transaction transaction) {
		RecurringTransaction recurring = new RecurringTransaction();
		recurring.setDescription(transaction.getDescription());
		recurring.setAmount(transaction.getAmount());
		recurring.setType(transaction.getType());
		recurring.setCategory(transaction.getCategory());
		recurring.setAccountId(transaction.getAccountId());
		recurring.setFrequency(transaction.getRecurrenceFrequency());
		recurring.setNextRunDate(nextRunDateAfter(transaction.getTransactionDate(), transaction.getRecurrenceFrequency()));
		recurringTransactionRepository.save(recurring);
	}

	private Transaction transactionFromRecurring(RecurringTransaction recurring) {
		Transaction transaction = new Transaction();
		transaction.setTransactionDate(recurring.getNextRunDate());
		transaction.setAmount(recurring.getAmount());
		transaction.setDescription(recurring.getDescription());
		transaction.setType(recurring.getType());
		transaction.setCategory(recurring.getCategory());
		transaction.setAccountId(recurring.getAccountId());
		transaction.setRecurring(true);
		transaction.setRecurrenceFrequency(recurring.getFrequency());
		return transaction;
	}

	private LocalDate nextRunDateAfter(LocalDate date, RecurrenceFrequency frequency) {
		RecurrenceFrequency targetFrequency = frequency == null ? RecurrenceFrequency.MONTHLY : frequency;
		return targetFrequency == RecurrenceFrequency.WEEKLY ? date.plusWeeks(1) : date.plusMonths(1);
	}

	private BigDecimal sum(List<Transaction> transactions, TransactionType type) {
		return transactions.stream()
				.filter(transaction -> transaction.getType() == type)
				.map(Transaction::getAmount)
				.filter(Objects::nonNull)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private Map<String, BigDecimal> expenseBreakdown(List<Transaction> transactions) {
		return transactions.stream()
				.filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
				.collect(Collectors.groupingBy(transaction -> transaction.getCategory().name(), LinkedHashMap::new, Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));
	}

	private List<CategoryExpense> categoryExpenses(List<Transaction> transactions) {
		return expenseBreakdown(transactions).entrySet().stream()
				.map(entry -> new CategoryExpense(entry.getKey(), entry.getValue()))
				.toList();
	}

	private void seedDashboardSampleDataIfEmpty() {
		if (transactionRepository.count() > 0) {
			return;
		}

		Account checking = accountRepository.findAll().stream().findFirst().orElseGet(() -> {
			Account account = new Account();
			account.setName("Checking");
			account.setType(AccountType.CHECKING);
			account.setOpeningBalance(new BigDecimal("1200.00"));
			return accountRepository.save(account);
		});

		if (accountRepository.count() == 1) {
			Account savings = new Account();
			savings.setName("Savings");
			savings.setType(AccountType.SAVINGS);
			savings.setOpeningBalance(new BigDecimal("3000.00"));
			accountRepository.save(savings);
		}

		YearMonth current = YearMonth.now();
		for (int index = 5; index >= 0; index--) {
			YearMonth month = current.minusMonths(index);
			LocalDate salaryDate = month.atDay(1);
			LocalDate foodDate = month.atDay(Math.min(8, month.lengthOfMonth()));
			LocalDate transportDate = month.atDay(Math.min(12, month.lengthOfMonth()));
			LocalDate entertainmentDate = month.atDay(Math.min(18, month.lengthOfMonth()));

			saveSampleTransaction("Salary", new BigDecimal("4200.00"), TransactionType.INCOME, Category.SALARY, checking.getId(), salaryDate);
			saveSampleTransaction("Groceries", new BigDecimal(180 + (index * 12)), TransactionType.EXPENSE, Category.FOOD, checking.getId(), foodDate);
			saveSampleTransaction("Transport", new BigDecimal(50 + (index * 5)), TransactionType.EXPENSE, Category.TRANSPORT, checking.getId(), transportDate);
			saveSampleTransaction("Entertainment", new BigDecimal(40 + (index * 3)), TransactionType.EXPENSE, Category.ENTERTAINMENT, checking.getId(), entertainmentDate);
		}

		if (budgetRepository.count() == 0) {
			upsertBudget(current.toString(), Category.FOOD, new BigDecimal("600.00"));
			upsertBudget(current.toString(), Category.TRANSPORT, new BigDecimal("180.00"));
			upsertBudget(current.toString(), Category.ENTERTAINMENT, new BigDecimal("220.00"));
			upsertBudget(current.toString(), Category.UTILITIES, new BigDecimal("300.00"));
		}
	}

	private void saveSampleTransaction(
			String description,
			BigDecimal amount,
			TransactionType type,
			Category category,
			Long accountId,
			LocalDate date) {
		Transaction transaction = new Transaction();
		transaction.setDescription(description);
		transaction.setAmount(amount);
		transaction.setType(type);
		transaction.setCategory(category);
		transaction.setAccountId(accountId);
		transaction.setTransactionDate(date);
		transaction.setRecurring(false);
		transaction.setRecurrenceFrequency(RecurrenceFrequency.MONTHLY);
		transactionRepository.save(transaction);
	}

	private BigDecimal netForAccount(Long accountId, List<Transaction> transactions) {
		return transactions.stream()
				.filter(transaction -> Objects.equals(transaction.getAccountId(), accountId))
				.map(transaction -> transaction.getType() == TransactionType.INCOME ? transaction.getAmount() : transaction.getAmount().negate())
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private LocalDate nextRun(RecurringTransaction recurring) {
		return recurring.getFrequency() == RecurrenceFrequency.WEEKLY
				? recurring.getNextRunDate().plusWeeks(1)
				: recurring.getNextRunDate().plusMonths(1);
	}

	private List<String> parseCsvLine(String line) {
		List<String> fields = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		boolean quoted = false;
		for (int index = 0; index < line.length(); index++) {
			char character = line.charAt(index);
			if (character == '"') {
				if (quoted && index + 1 < line.length() && line.charAt(index + 1) == '"') {
					current.append('"');
					index++;
				} else {
					quoted = !quoted;
				}
			} else if (character == ',' && !quoted) {
				fields.add(current.toString());
				current.setLength(0);
			} else {
				current.append(character);
			}
		}
		fields.add(current.toString());
		return fields;
	}

	private String normalizeEnum(String value) {
		return value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
	}

	private <T> List<T> safeList(List<T> values) {
		return values == null ? List.of() : values;
	}

	private String escapeCsv(String value) {
		if (value == null) {
			return "";
		}
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}
}
