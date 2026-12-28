package com.bankcore.dto.response;

import com.bankcore.entity.Enums.TransactionStatus;
import com.bankcore.entity.Enums.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        Long id,
        String transactionReference,
        TransactionType transactionType,
        TransactionStatus status,
        Long sourceAccountId,
        String destinationAccountNumber,
        BigDecimal amount,
        String description,
        Instant createdAt,
        Instant completedAt
) {
}