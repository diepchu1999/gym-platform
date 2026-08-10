package com.gym.pt.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PtSessionPassSqlContractTests {
    @Test
    void consumeIsAtomicAndGrandfathersOnlyCompletedSessions() throws IOException {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/pt/consume_session_pass.sql"
        ));

        assertTrue(sql.startsWith("UPDATE pt.pt_session_pass"));
        assertTrue(sql.contains("remaining_sessions > 0"));
        assertTrue(sql.contains("status = 'ACTIVE'"));
        assertTrue(sql.contains("trainer_tier_scope_id = :trainerTierId"));
        assertTrue(sql.contains("booking_history.pt_session_pass_id = session_pass.id"));
        assertTrue(sql.contains("booking_history.trainer_id = :trainerId"));
        assertTrue(sql.contains("booking_history.completed_by_trainer_at IS NOT NULL"));
    }

    @Test
    void restorationReactivatesOnlyAStillValidUsedUpPass() throws IOException {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/pt/restore_session_pass.sql"
        ));

        assertTrue(sql.startsWith("UPDATE pt.pt_session_pass"));
        assertTrue(sql.contains("remaining_sessions < total_sessions"));
        assertTrue(sql.contains("status = 'USED_UP'"));
        assertTrue(sql.contains("valid_to > :restoredAt"));
        assertTrue(sql.contains("THEN 'ACTIVE'"));
        assertTrue(sql.contains("valid_to <= :restoredAt"));
        assertTrue(sql.contains("THEN 'EXPIRED'"));
    }
}
