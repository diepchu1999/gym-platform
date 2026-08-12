package com.gym.massage.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MassageRecoveryCreditSqlContractTests {
    @Test
    void consumesOneUnexpiredCreditAtomicallyBeforeItCanBeReused() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/massage/consume_recovery_credit.sql"
        )).toLowerCase();

        assertTrue(sql.contains("consumed_at is null"));
        assertTrue(sql.contains("expires_at > :eligibleat"));
        assertTrue(sql.contains("limit 1"));
        assertTrue(sql.contains("for update skip locked"));
        assertTrue(sql.contains("set consumed_by_booking_id = :bookingid"));
    }

    @Test
    void grantUsesThirtyDayCapAndSourceMembershipExpiryAndClaimsOnce() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/massage/grant_recovery_credit.sql"
        )).toLowerCase();

        assertTrue(sql.contains("free_quota_restored_at is null"));
        assertTrue(sql.contains("least("));
        assertTrue(sql.contains("source_vip_valid_to"));
        assertTrue(sql.contains("on conflict (source_booking_id) do nothing"));
    }
}
