package com.finance.finance_tracker.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class RecurringTransaction {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	private String description;

	@NotNull
	@Positive
	private BigDecimal amount;

	@NotNull
	@Enumerated(EnumType.STRING)
	private TransactionType type;

	@NotNull
	@Enumerated(EnumType.STRING)
	private Category category = Category.OTHER;

	@NotNull
	@Enumerated(EnumType.STRING)
	private RecurrenceFrequency frequency = RecurrenceFrequency.MONTHLY;

	@NotNull
	private LocalDate nextRunDate = LocalDate.now();

	private Long accountId;
	private boolean active = true;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public TransactionType getType() {
		return type;
	}

	public void setType(TransactionType type) {
		this.type = type;
	}

	public Category getCategory() {
		return category;
	}

	public void setCategory(Category category) {
		this.category = category;
	}

	public RecurrenceFrequency getFrequency() {
		return frequency;
	}

	public void setFrequency(RecurrenceFrequency frequency) {
		this.frequency = frequency;
	}

	public LocalDate getNextRunDate() {
		return nextRunDate;
	}

	public void setNextRunDate(LocalDate nextRunDate) {
		this.nextRunDate = nextRunDate;
	}

	public Long getAccountId() {
		return accountId;
	}

	public void setAccountId(Long accountId) {
		this.accountId = accountId;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}
