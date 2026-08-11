package com.gym.notification.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationSqlContractTests {
    @Test
    void deliveryTransitionsAreGuardedAndFailureIncrementsRetryCount()
            throws IOException {
        String sent = readSql("mark_notification_sent.sql");
        String failed = readSql("mark_notification_failed.sql");

        assertTrue(sent.contains("status = 'PENDING'"));
        assertTrue(sent.contains("status = 'SENT'"));
        assertTrue(failed.contains("status = 'PENDING'"));
        assertTrue(failed.contains("status = 'FAILED'"));
        assertTrue(failed.contains("retry_count = retry_count + 1"));
    }

    @Test
    void searchIsBranchScopedAndUsesWindowCount() throws IOException {
        String search = readSql("search_notifications.sql");

        assertTrue(search.contains("branch_id = :branchId"));
        assertTrue(search.contains("count(*) OVER ()"));
    }

    @Test
    void migrationEnforcesHonestLifecycleAndSuperAdminGrant() throws IOException {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V055__notification_queue_foundation.sql"
        ));

        assertTrue(migration.contains("notification_message_code_seq"));
        assertTrue(migration.contains("ck_notification_delivery_lifecycle"));
        assertTrue(migration.contains("status = 'SENT'"));
        assertTrue(migration.contains("sent_at IS NOT NULL"));
        assertTrue(migration.contains("status = 'FAILED'"));
        assertTrue(migration.contains("failed_at IS NOT NULL"));
        assertTrue(migration.contains("('SUPER_ADMIN', 'NOTIFICATION_VIEW')"));
    }

    private static String readSql(String file) throws IOException {
        return Files.readString(Path.of("src/main/resources/sql/notification/" + file));
    }
}
