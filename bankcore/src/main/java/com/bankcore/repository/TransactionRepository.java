package com.bankcore.repository;

import com.bankcore.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    boolean existsByTransactionReference(String transactionReference);
    List<Transaction> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Transaction> findByTransactionReference(String transactionReference);
    List<Transaction> findByCustomerId(Long customerId);
    Optional<Transaction> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);
}
