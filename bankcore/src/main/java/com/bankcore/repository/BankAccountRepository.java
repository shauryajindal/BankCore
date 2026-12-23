package com.bankcore.repository;

import com.bankcore.entity.BankAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BankAccountRepository extends JpaRepository<BankAccount,Long> {

    Optional<BankAccount> findByAccountNumber(String bankAccountNumber);
    List<BankAccount> findByCustomerId(Long customerId);
    Optional<BankAccount> findByLedgerAccountId(Long ledgerAccountId);
    boolean existsByCustomerId(Long customerId);
    boolean existsByAccountNumber(String accountNumber);
    Optional<BankAccount> findByIdAndCustomerId(Long id,Long customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BankAccount b WHERE b.id = :accountId ")
    Optional<BankAccount> findByIdForUpdate(@Param("accountId") Long accountId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
           SELECT b 
           FROM BankAccount b
           WHERE b.id IN :accountIds
           ORDER BY b.id ASC
           """)
    List<BankAccount> findAllByIdInForUpdate(@Param("accountIds") List<Long> accountIds);


}
