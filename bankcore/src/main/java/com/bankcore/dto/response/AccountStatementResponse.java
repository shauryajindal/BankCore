package com.bankcore.dto.response;

import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountStatementResponse(
        String accountNumber,
        Instant fromInclusive,
        Instant toExclusive,
        BigDecimal openingBalance,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        BigDecimal closingBalance,
        Page<AccountActivityResponse> entries
) {
}