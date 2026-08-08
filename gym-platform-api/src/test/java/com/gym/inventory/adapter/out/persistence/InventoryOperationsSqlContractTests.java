package com.gym.inventory.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryOperationsSqlContractTests {
    @Test
    void transferOutUsesAtomicStockGuardAndLedgerEntry() throws IOException {
        String sql = readSql("record_stock_transfer_out.sql");

        assertTrue(sql.contains("quantity >= :quantity"));
        assertTrue(sql.contains("'TRANSFER_OUT'"));
        assertTrue(sql.contains("INSERT INTO inventory.stock_movement"));
    }

    @Test
    void fefoLockExcludesOnlyAlreadyExpiredBatches() throws IOException {
        String sql = readSql("lock_issuable_batches_fefo.sql");

        assertTrue(sql.contains("expiry_date >= :transactionDate"));
        assertTrue(sql.contains("expiry_date ASC NULLS LAST, batch.id ASC"));
        assertTrue(sql.contains("FOR UPDATE OF batch"));
    }

    @Test
    void adjustmentDoesNotApplyExpiryGate() throws IOException {
        String sql = readSql("adjust_product_batch.sql");

        assertFalse(sql.contains("CURRENT_DATE"));
        assertFalse(sql.contains("expiry_date >="));
        assertTrue(sql.contains("quantity + :quantityDelta >= 0"));
    }

    @Test
    void saleUsesAtomicStockGuardAndNegativeLedgerEntry() throws IOException {
        String sql = readSql("record_inventory_sale.sql");

        assertTrue(sql.contains("quantity >= :quantity"));
        assertTrue(sql.contains("WITH stock_change AS"));
        assertTrue(sql.contains("INSERT INTO inventory.stock_movement"));
        assertTrue(sql.contains("'SALE'"));
        assertTrue(sql.contains("-:quantity"));
        assertTrue(sql.contains("'CUSTOMER_ORDER_ITEM'"));
        assertTrue(sql.contains(":orderCode"));
        assertTrue(sql.contains("CROSS JOIN movement"));
    }

    @Test
    void saleMigrationKeepsLogicalOrderReferenceWithoutCrossSchemaJoin()
            throws IOException {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/"
                        + "V049__inventory_sale_movement_reference.sql"
        ));

        assertTrue(migration.contains("ADD COLUMN reference_code VARCHAR(40)"));
        assertTrue(migration.contains("ix_product_batch_expired_with_stock"));
    }

    @Test
    void migrationDefersBatchAggregateInvariantUntilTransactionCommit()
            throws IOException {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/"
                        + "V047__inventory_batch_transfer_adjustment.sql"
        ));

        assertTrue(migration.contains("ck_batch_stock_consistency"));
        assertTrue(migration.contains("DEFERRABLE INITIALLY DEFERRED"));
        assertTrue(migration.contains("ck_stock_transfer_batch_total"));
    }

    private static String readSql(String file) throws IOException {
        return Files.readString(Path.of("src/main/resources/sql/inventory/" + file));
    }
}
