package com.gym.equipment.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentSqlContractTests {
    @Test
    void ticketLifecycleUpdatesAreGuardedByExpectedStatus() throws IOException {
        assertGuarded("assign_ticket.sql", "NEW", "ASSIGNED");
        assertGuarded("start_ticket.sql", "ASSIGNED", "IN_PROGRESS");
        assertGuarded("wait_for_customer.sql", "IN_PROGRESS", "WAITING_CUSTOMER");
        assertGuarded("resolve_ticket.sql", "WAITING_CUSTOMER", "RESOLVED");
        assertGuarded("close_ticket.sql", "RESOLVED", "CLOSED");
    }

    @Test
    void allSearchesUseWindowCount() throws IOException {
        assertTrue(readSql("search_assets.sql").contains("count(*) OVER ()"));
        assertTrue(readSql("search_tickets.sql").contains("count(*) OVER ()"));
        assertTrue(readSql("search_history.sql").contains("count(*) OVER ()"));
    }

    @Test
    void migrationAddsCodesPermissionsAndAuditActor() throws IOException {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V050__prepare_equipment_maintenance.sql"
        ));

        assertTrue(migration.contains("equipment_asset_code_seq"));
        assertTrue(migration.contains("maintenance_ticket_code_seq"));
        assertTrue(migration.contains("MAINTENANCE_VIEW"));
        assertTrue(migration.contains("MAINTENANCE_REPORT"));
        assertTrue(migration.contains("SUPER_ADMIN"));
        assertTrue(migration.contains("entered_by_staff_id BIGINT NOT NULL"));
    }

    private static void assertGuarded(
            String file,
            String expected,
            String target
    ) throws IOException {
        String sql = readSql(file);
        assertTrue(sql.contains("status = '" + expected + "'"));
        assertTrue(sql.contains("status = '" + target + "'"));
    }

    private static String readSql(String file) throws IOException {
        return Files.readString(Path.of("src/main/resources/sql/equipment/" + file));
    }
}
