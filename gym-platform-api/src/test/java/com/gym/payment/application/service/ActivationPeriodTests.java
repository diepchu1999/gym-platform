package com.gym.payment.application.service;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ActivationPeriodTests {
    @Test
    void usesOneActivationInstantAndThePackageDuration() {
        OffsetDateTime activatedAt = OffsetDateTime.of(
                2026,
                8,
                3,
                10,
                15,
                0,
                0,
                ZoneOffset.UTC
        );

        ActivationPeriod period = ActivationPeriod.from(activatedAt, 30);

        assertEquals(activatedAt, period.effectiveFrom());
        assertEquals(activatedAt.plusDays(30), period.effectiveTo());
    }

    @Test
    void rejectsMissingOrNonPositiveDuration() {
        OffsetDateTime activatedAt = OffsetDateTime.now(ZoneOffset.UTC);

        assertThrows(DomainException.class, () -> ActivationPeriod.from(activatedAt, null));
        assertThrows(DomainException.class, () -> ActivationPeriod.from(activatedAt, 0));
        assertThrows(DomainException.class, () -> ActivationPeriod.from(activatedAt, -1));
    }
}
