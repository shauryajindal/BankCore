package com.bankcore.repository;

import com.bankcore.entity.Card;
import com.bankcore.entity.Enums.CardStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, Long> {
    Optional<Card> findByCardReference(String cardReference);
    List<Card> findByBankAccountId(Long bankAccountId);
    boolean existsByCardReference(String cardReference);
    List<Card> findByCardStatus(CardStatus cardStatus);
    List<Card> findByBankAccountIdAndCardStatus(Long bankAccountId, CardStatus cardStatus);
}
