package com.bankcore.repository;

import com.bankcore.entity.TransactionEventInbox;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionEventInboxRepository
        extends JpaRepository<TransactionEventInbox, String> {
}