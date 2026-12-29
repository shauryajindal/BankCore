package com.bankcore.repository;

import com.bankcore.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    boolean existsByTransactionReference(String transactionReference);
    List<Transaction> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Transaction> findByTransactionReference(String transactionReference);
    List<Transaction> findByCustomerId(Long customerId);
    Optional<Transaction> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    @Query("""
        select coalesce(sum(t.amount),0)
        from Transaction t
        where t.sourceBankAccount.id=:accountId
        and t.status=com.bankcore.entity.Enums.TransactionStatus.COMPLETED
        and t.completedAt>=:start
        and t.completedAt<:end
""")
    BigDecimal sumCompletedOutGoingAmount(
            @Param("accountId") long accountId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
      select count(t)
      from Transaction t
      where t.customer.id=:customerId
      and t.sourceBankAccount IS NOT NULL
      and t.status=com.bankcore.entity.Enums.TransactionStatus.COMPLETED
      and t.completedAt>=:from
      and t.completedAt<=:to
""")
    long countCompletedOutgoingDuring(
            @Param("customerId") long customerId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

}
