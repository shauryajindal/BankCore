package com.bankcore.dto.response;

import com.bankcore.entity.Enums.AccountStatus;
import com.bankcore.entity.Enums.AccountType;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
        Long id,
        String accountNumber,
        AccountType accountType,
        AccountStatus accountStatus,
        BigDecimal balance,
        BigDecimal dailyTransactionLimit,
        BigDecimal yearlyTransactionLimit,
        Instant createdAt
) {
}
