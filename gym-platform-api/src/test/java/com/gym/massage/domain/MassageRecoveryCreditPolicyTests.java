package com.gym.massage.domain;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MassageRecoveryCreditPolicyTests {
    private static final OffsetDateTime APPROVED_AT =
            OffsetDateTime.parse("2026-08-12T09:00:00Z");

    @Test
    void expiresAfterThirtyDaysWhenVipMembershipLivesLonger() {
        assertEquals(
                APPROVED_AT.plusDays(30),
                MassageRecoveryCreditPolicy.expiresAt(
                        APPROVED_AT,
                        APPROVED_AT.plusDays(90)
                )
        );
    }

    @Test
    void expiresWithSourceVipMembershipWhenItEndsFirst() {
        assertEquals(
                APPROVED_AT.plusDays(10),
                MassageRecoveryCreditPolicy.expiresAt(
                        APPROVED_AT,
                        APPROVED_AT.plusDays(10)
                )
        );
    }
}
