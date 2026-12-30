package com.bankcore.service;

import com.bankcore.entity.BankAccount;
import com.bankcore.entity.Enums.TransactionStatus;
import com.bankcore.entity.OutboxEvent;
import com.bankcore.entity.Transaction;
import com.bankcore.event.BankEvent;
import com.bankcore.event.TransactionCompletedData;
import com.bankcore.repository.OutboxRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final String EVENT_TYPE="TRANSACTION_COMPLETED";
    private final OutboxRepository outboxRepository;
    private final JsonMapper jsonMapper;

    @Transactional(
            propagation=Propagation.MANDATORY
    )
    public void recordCompleted(Transaction transaction){

        if(transaction.getId()==null ||
        transaction.getStatus()!= TransactionStatus.COMPLETED
        || transaction.getCompletedAt()==null){
            throw new IllegalStateException(
                    "Completion events require a persisted, completed transaction"
            );
        }

        BankAccount source=transaction.getSourceBankAccount();
        BankAccount destination=transaction.getDestinationBankAccount();

        TransactionCompletedData data=new TransactionCompletedData(
                transaction.getId(),
                transaction.getTransactionReference(),
                transaction.getTransactionType().name(),
                transaction.getCustomer().getId(),
                transaction.getInitiatedByCustomerId(),
                source==null?null: source.getId(),
                source==null?null: source.getCustomer().getId(),
                destination==null?null: destination.getId(),
                destination==null?null: destination.getCustomer().getId(),
                transaction.getBeneficiaryId(),
                transaction.getAmount().toPlainString(),
                "INR"
        );

        String eventId= OutboxEvent.newEventId();
        String aggregateId=transaction.getId().toString();

        BankEvent envelope=new BankEvent(
                eventId,
                EVENT_TYPE,
                1,
                transaction.getCompletedAt(),
                "bankcore",
                "TRANSACTION",
                aggregateId,
                transaction.getTransactionReference(),
                data
        );

        String payload=jsonMapper.writeValueAsString(envelope);

        outboxRepository.save(
                OutboxEvent.pending(
                        eventId,
                        EVENT_TYPE,
                        "TRANSACTION",
                        aggregateId,
                        transaction.getCustomer().getId().toString(),
                        payload
                )
        );
    }

}
