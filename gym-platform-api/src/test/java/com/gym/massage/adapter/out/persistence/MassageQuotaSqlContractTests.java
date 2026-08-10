package com.gym.massage.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MassageQuotaSqlContractTests {
    private static final Path SQL = Path.of("src/main/resources/sql/massage");

    @Test
    void consumesOnlyWhenAFreeSessionRemains() throws IOException {
        String sql = normalized("consume_free_quota.sql");

        assertTrue(sql.contains("free_used_count = free_used_count + 1"));
        assertTrue(sql.contains("free_used_count < total_free_count"));
    }

    @Test
    void preservesTheHigherWeeklySnapshot() throws IOException {
        String sql = normalized("upsert_weekly_usage.sql");

        assertTrue(sql.contains("on conflict (member_id, week_start_date) do update"));
        assertTrue(sql.contains("greatest("));
    }

    @Test
    void claimsTheBookingBeforeRestoringQuota() throws IOException {
        String sql = normalized("restore_free_quota.sql");

        assertTrue(sql.contains("free_quota_restored_at is null"));
        assertTrue(sql.contains("free_used_count = usage.free_used_count - 1"));
        assertTrue(sql.contains("usage.free_used_count > 0"));
    }

    private static String normalized(String filename) throws IOException {
        return Files.readString(SQL.resolve(filename))
                .toLowerCase()
                .replaceAll("\\s+", " ")
                .trim();
    }
}
