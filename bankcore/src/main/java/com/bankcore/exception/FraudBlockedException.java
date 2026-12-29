package com.bankcore.exception;

public class FraudBlockedException extends RuntimeException {
    public FraudBlockedException() {
        super(
                "Transaction blocked by risk policy"
        );
    }
}
