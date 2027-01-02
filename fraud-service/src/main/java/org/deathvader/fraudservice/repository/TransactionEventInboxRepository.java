package org.deathvader.fraudservice.repository;

import org.deathvader.fraudservice.entity.TransactionEventInbox;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionEventInboxRepository
        extends JpaRepository<TransactionEventInbox, String> {
}
