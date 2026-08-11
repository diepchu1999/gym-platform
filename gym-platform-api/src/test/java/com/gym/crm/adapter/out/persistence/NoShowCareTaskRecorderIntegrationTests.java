package com.gym.crm.adapter.out.persistence;

import com.gym.crm.api.NoShowCareTaskRecorder;
import com.gym.crm.api.NoShowCareTaskRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class NoShowCareTaskRecorderIntegrationTests {
    private final UUID sourceEventId = UUID.randomUUID();

    @Autowired
    private NoShowCareTaskRecorder recorder;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM crm.crm_care_task WHERE source_event_id = ?", sourceEventId);
    }

    @Test
    void replayedNoShowEventCreatesOneUnassignedTask() {
        OffsetDateTime noShowAt = OffsetDateTime.parse("2026-08-11T03:30:00Z");
        NoShowCareTaskRequest request = new NoShowCareTaskRequest(
                sourceEventId,
                9_000_001L,
                "BKG-P9-REPLAY",
                9_000_002L,
                9_000_003L,
                noShowAt
        );

        transactions.executeWithoutResult(status -> {
            recorder.record(request);
            recorder.record(request);
        });

        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM crm.crm_care_task WHERE source_event_id = ?",
                Integer.class,
                sourceEventId
        );
        TaskProbe task = jdbc.queryForObject(
                """
                SELECT assigned_to, related_booking_code, due_at
                FROM crm.crm_care_task
                WHERE source_event_id = ?
                """,
                (rs, rowNum) -> new TaskProbe(
                        rs.getObject("assigned_to", Long.class),
                        rs.getString("related_booking_code"),
                        rs.getObject("due_at", OffsetDateTime.class)
                ),
                sourceEventId
        );

        assertEquals(1, count);
        assertNull(task.assignedTo());
        assertEquals("BKG-P9-REPLAY", task.bookingCode());
        assertEquals(noShowAt, task.dueAt());
    }

    private record TaskProbe(Long assignedTo, String bookingCode, OffsetDateTime dueAt) {
    }
}
