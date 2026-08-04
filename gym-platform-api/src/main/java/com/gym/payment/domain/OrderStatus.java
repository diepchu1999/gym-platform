package com.gym.payment.domain;

public enum OrderStatus {
    DRAFT,
    PENDING_PAYMENT,
    PAID,
    CANCELLED,
    REFUNDED,
    PARTIALLY_REFUNDED
}
