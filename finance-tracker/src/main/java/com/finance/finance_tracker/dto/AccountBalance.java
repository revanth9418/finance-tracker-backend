package com.finance.finance_tracker.dto;

import com.finance.finance_tracker.model.Account;

import java.math.BigDecimal;

public record AccountBalance(Account account, BigDecimal balance) {
}
