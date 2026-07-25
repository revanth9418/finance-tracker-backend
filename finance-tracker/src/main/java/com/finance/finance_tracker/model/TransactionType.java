package com.finance.finance_tracker.model;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum TransactionType {
	INCOME,
	EXPENSE;

	@JsonCreator
	public static TransactionType from(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return TransactionType.valueOf(value.trim().toUpperCase());
	}
}
