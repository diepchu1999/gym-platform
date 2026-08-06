package com.gym.booking.domain;

public enum BookingEventType {
    CREATED,
    HOLD_CREATED,
    CONFIRMED,
    CHECKED_IN,
    STARTED,
    COMPLETED,
    ABORTED,
    RESOURCE_REASSIGNED,
    HOLD_30M,
    CANCELLED,
    NO_SHOW,
    EXPIRED
}
