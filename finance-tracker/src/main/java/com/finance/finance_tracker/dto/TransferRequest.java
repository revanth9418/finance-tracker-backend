package com.finance.finance_tracker.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransferRequest(
		@NotNull Long fromAccountId,
		@NotNull Long toAccountId,
		@NotNull @Positive BigDecimal amount,
		LocalDate transferDate,
		String description
) {
}
