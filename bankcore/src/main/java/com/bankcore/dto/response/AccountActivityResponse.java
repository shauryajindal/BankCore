package com.bankcore.dto.response;

import com.bankcore.entity.Enums.EntryType;
import com.bankcore.entity.Enums.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountActivityResponse(
        Long ledgerEntryId,
        String transactionReference,
        TransactionType transactionType,
        EntryType entryType,
        BigDecimal amount,
        String description,
        Instant completedAt
) {
}