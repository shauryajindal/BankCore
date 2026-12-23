package com.bankcore.entity;

import com.bankcore.entity.Enums.CardStatus;
import com.bankcore.entity.Enums.CardType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.YearMonth;

@Getter
@Setter
@NoArgsConstructor(access= AccessLevel.PROTECTED)
@Entity
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="bank_account_id",nullable=false)
    @NotNull
    private BankAccount bankAccount;

    @Column(nullable=false,length=30,unique=true)
    @NotBlank
    @Size(max=30)
    private String cardReference;

    @Column(nullable=false,length=4)
    @NotNull
    @Pattern(regexp = "\\d{4}")
    private String lastFourDigits;

    @Enumerated(EnumType.STRING)
    @Column(length = 10,nullable = false)
    @NotNull
    private CardType cardType;

    @Column(nullable = false,length=7)
    @NotNull
    private YearMonth expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 10,nullable = false)
    @NotNull
    private CardStatus cardStatus;

    @Column(nullable = false,updatable=false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate(){
        this.createdAt = Instant.now();
    }
}
