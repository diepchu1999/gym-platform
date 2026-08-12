package com.gym.messaging.domain;

public enum OutboxEventStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
