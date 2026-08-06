package com.gym.booking.domain;

public enum BookingStatus {
    DRAFT,
    PENDING_PAYMENT,
    CONFIRMED,
    WAITING_CUSTOMER_CONFIRMATION,
    CHECKED_IN,
    IN_PROGRESS,
    COMPLETED,
    ABORTED,
    CANCELLED,
    NO_SHOW,
    EXPIRED,
    REFUNDED
}
