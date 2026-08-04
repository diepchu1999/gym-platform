package com.gym.payment.domain;

public enum PaymentMethod {
    ONLINE,
    COUNTER_CASH,
    COUNTER_CARD,
    INSTALLMENT;

    public boolean isCounter() {
        return this == COUNTER_CASH || this == COUNTER_CARD;
    }
}
