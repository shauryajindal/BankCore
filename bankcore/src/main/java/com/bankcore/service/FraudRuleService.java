package com.bankcore.service;

import com.bankcore.exception.FraudBlockedException;
import com.bankcore.repository.TransactionRepository;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Slf4j
@Service
public class FraudRuleService {
    private final TransactionRepository transactionRepository;
    private final BigDecimal maxOutgoingAmount;
    private final long windowSeconds;
    private final long maxOutgoingCount;

    public FraudRuleService(
            TransactionRepository transactionRepository,
            @Value("${bankcore.fraud.max-outgoing-amount}")
            BigDecimal maxOutgoingAmount,
            @Value("${bankcore.fraud.window-seconds}")
            long windowSeconds,
            @Value("${bankcore.fraud.max-outgoing-count}")
            long maxOutgoingCount
    ){
        if(maxOutgoingAmount.signum()<=0
        || windowSeconds<=0
                || windowSeconds> 86400
                || maxOutgoingCount<=0
        ){
            throw new IllegalStateException("Invalid fraud rule configuration");
        }
        this.transactionRepository = transactionRepository;
        this.maxOutgoingAmount = maxOutgoingAmount;
        this.windowSeconds = windowSeconds;
        this.maxOutgoingCount = maxOutgoingCount;
    }

    @Transactional(propagation= Propagation.MANDATORY)
    public void checkOutgoing(
            long customerId,
            BigDecimal amount,
            Instant now
    ){
        if(amount.compareTo(maxOutgoingAmount)>0){
            block(customerId,"OUTGOING_AMOUNT_THRESHOLD");
        }

        long recentCounts= transactionRepository.countCompletedOutgoingDuring(
                customerId,
                now.minusSeconds(windowSeconds),
                now
        );
        if(recentCounts>=maxOutgoingCount){
            block(customerId, "OUTGOING_VELOCITY");
        }

    }

    private void block(long customerId,String ruleCode){
        log.warn(
                "Outgoing transaction blocked: customerId={} , rule={}",
                customerId,
                ruleCode
        );

        throw new FraudBlockedException();
    }


}
