package com.gym.payment.domain;

public enum PaymentStatus {
    UNPAID,
    PENDING_PAYMENT,
    PAID,
    FAILED,
    EXPIRED,
    REFUNDED,
    PARTIALLY_REFUNDED
}
