package com.finance.finance_tracker.model;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum RecurrenceFrequency {
	WEEKLY,
	MONTHLY;

	@JsonCreator
	public static RecurrenceFrequency from(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return RecurrenceFrequency.valueOf(value.trim().toUpperCase());
	}
}
