package com.gym.audit.adapter.out.persistence;

import com.gym.audit.api.AuditActor;
import com.gym.audit.api.AuditEntity;
import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class AuditLogAppendOnlyIntegrationTests {
    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private AuditRecorder auditRecorder;

    @Test
    void recorderRequiresAnExistingBusinessTransaction() {
        assertThrows(
                IllegalTransactionStateException.class,
                () -> auditRecorder.record(new AuditRecord(
                        AuditActor.system(),
                        "TEST_ACTION",
                        AuditEntity.global("TEST_ENTITY", 1L, "TEST-001"),
                        null,
                        Map.of("status", "DONE")
                ))
        );
    }

    @Test
    void recorderSerializesTypedSnapshotInsideTheBusinessTransaction() {
        String code = "TEST-" + UUID.randomUUID().toString().substring(0, 8);
        assertThrows(TestRollback.class, () ->
                transactions.executeWithoutResult(ignored -> {
                    auditRecorder.record(new AuditRecord(
                            AuditActor.system(),
                            "TEST_ACTION",
                            AuditEntity.branchScoped("TEST_ENTITY", 1L, code, 1L),
                            new TestSnapshot("PENDING"),
                            new TestSnapshot("DONE")
                    ));
                    assertEquals(1, jdbc.queryForObject(
                            "SELECT count(*) FROM audit.audit_log WHERE entity_code = ?",
                            Integer.class,
                            code
                    ));
                    throw new TestRollback();
                })
        );
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM audit.audit_log WHERE entity_code = ?",
                Integer.class,
                code
        ));
    }

    @Test
    void databaseRejectsUpdateAndDelete() {
        RuntimeException updateFailure = assertThrows(RuntimeException.class, () ->
                transactions.executeWithoutResult(ignored -> {
                    long id = insertAuditRow();
                    jdbc.update(
                            "UPDATE audit.audit_log SET action = 'CHANGED' WHERE id = ?",
                            id
                    );
                })
        );
        assertTrue(allMessages(updateFailure).contains("append-only"));

        RuntimeException deleteFailure = assertThrows(RuntimeException.class, () ->
                transactions.executeWithoutResult(ignored -> {
                    long id = insertAuditRow();
                    jdbc.update("DELETE FROM audit.audit_log WHERE id = ?", id);
                })
        );
        assertTrue(allMessages(deleteFailure).contains("append-only"));
    }

    private long insertAuditRow() {
        String code = "TEST-" + UUID.randomUUID().toString().substring(0, 8);
        return jdbc.queryForObject(
                """
                INSERT INTO audit.audit_log(
                    actor_type, actor_code, action, entity_type, entity_code
                )
                VALUES ('SYSTEM', 'SYSTEM', 'TEST_ACTION', 'TEST_ENTITY', ?)
                RETURNING id
                """,
                Long.class,
                code
        );
    }

    private static String allMessages(Throwable throwable) {
        StringBuilder messages = new StringBuilder();
        for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
            messages.append(cause.getMessage()).append('\n');
        }
        return messages.toString();
    }

    private record TestSnapshot(String status) {
    }

    private static final class TestRollback extends RuntimeException {
    }
}
