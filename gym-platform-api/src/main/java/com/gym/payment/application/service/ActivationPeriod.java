package com.gym.payment.application.service;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;

record ActivationPeriod(OffsetDateTime effectiveFrom, OffsetDateTime effectiveTo) {
    static ActivationPeriod from(OffsetDateTime activatedAt, Integer durationDays) {
        if (activatedAt == null) {
            throw DomainException.validation("activatedAt is required");
        }
        requirePositiveDuration(durationDays);
        return new ActivationPeriod(activatedAt, activatedAt.plusDays(durationDays));
    }

    static void requirePositiveDuration(Integer durationDays) {
        if (durationDays == null || durationDays <= 0) {
            throw DomainException.validation("Main package durationDays must be > 0");
        }
    }
}
