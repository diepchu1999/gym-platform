package com.gym.inventory.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BatchExpiryPolicyTests {
    private static final LocalDate TODAY = LocalDate.of(2026, 8, 8);

    @Test
    void batchExpiredYesterdayCannotBeSoldOrIssued() {
        assertFalse(BatchExpiryPolicy.canIssue(TODAY.minusDays(1), TODAY));
    }

    @Test
    void batchExpiringTodayCanStillBeSold() {
        assertTrue(BatchExpiryPolicy.canIssue(TODAY, TODAY));
    }

    @Test
    void batchWithoutExpiryIsNotBlocked() {
        assertTrue(BatchExpiryPolicy.canIssue(null, TODAY));
    }
}
