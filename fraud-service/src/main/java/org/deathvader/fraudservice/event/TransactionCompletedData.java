package org.deathvader.fraudservice.event;

public record TransactionCompletedData(
        Long transactionId,
        String transactionReference,
        String transactionType,
        Long customerId,
        Long initiatedByCustomerId,
        Long sourceAccountId,
        Long sourceCustomerId,
        Long destinationAccountId,
        Long destinationCustomerId,
        Long beneficiaryId,
        String amount,
        String currency
) {
}
