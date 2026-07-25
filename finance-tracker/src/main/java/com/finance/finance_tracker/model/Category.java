package com.finance.finance_tracker.model;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum Category {
	FOOD,
	TRANSPORT,
	ENTERTAINMENT,
	HOUSING,
	UTILITIES,
	HEALTHCARE,
	SHOPPING,
	EDUCATION,
	SAVINGS,
	SALARY,
	OTHER;

	@JsonCreator
	public static Category from(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return Category.valueOf(value.trim().toUpperCase());
	}
}
