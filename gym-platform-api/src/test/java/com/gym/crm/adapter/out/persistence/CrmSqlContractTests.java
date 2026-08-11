package com.gym.crm.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CrmSqlContractTests {
    @Test
    void lifecycleUpdatesAreGuardedByCurrentStatus() throws IOException {
        assertContains("mark_lead_contacted.sql", "status = 'NEW'");
        assertContains("convert_lead.sql", "status = 'TRIAL_REGISTERED'");
        assertContains("start_care_task.sql", "status = 'OPEN'");
        assertContains("complete_care_task.sql", "status = 'IN_PROGRESS'");
        assertContains("assign_ticket.sql", "status = 'NEW'");
        assertContains("close_ticket.sql", "status = 'RESOLVED'");
    }

    @Test
    void allSearchesUseWindowCount() throws IOException {
        assertContains("search_leads.sql", "count(*) OVER ()");
        assertContains("search_care_tasks.sql", "count(*) OVER ()");
        assertContains("search_care_notes.sql", "count(*) OVER ()");
        assertContains("search_tickets.sql", "count(*) OVER ()");
    }

    @Test
    void migrationAddsBranchSnapshotsCodesAndSuperAdminGrants() throws IOException {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V054__crm_foundation.sql"
        ));
        assertTrue(migration.contains("crm_lead_code_seq"));
        assertTrue(migration.contains("crm_care_task_code_seq"));
        assertTrue(migration.contains("crm_care_note_code_seq"));
        assertTrue(migration.contains("crm_ticket_code_seq"));
        assertTrue(migration.contains("CRM_TICKET_MANAGE"));
        assertTrue(migration.contains("('SUPER_ADMIN', 'CRM_VIEW')"));
    }

    private static void assertContains(String file, String expected) throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/crm/" + file));
        assertTrue(sql.contains(expected));
    }
}
