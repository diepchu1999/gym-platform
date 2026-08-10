package com.gym.inventory.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryReceiptSqlContractTests {
    @Test
    void receiptClaimIsGuardedByOrderedStatus() throws IOException {
        String sql = read("claim_purchase_order_receipt.sql");

        assertTrue(sql.contains("status = 'ORDERED'"));
        assertTrue(sql.contains("SET status = 'RECEIVED'"));
    }

    @Test
    void receiptUpdatesCounterAndLedgerInOneStatement() throws IOException {
        String sql = read("receive_purchase_order_item.sql");

        assertTrue(sql.contains("WITH stock_change AS"));
        assertTrue(sql.contains("INSERT INTO inventory.inventory_stock"));
        assertTrue(sql.contains("INSERT INTO inventory.stock_movement"));
        assertTrue(sql.contains("'IMPORT'"));
        assertTrue(sql.contains("'PURCHASE_ORDER_ITEM'"));
        assertTrue(sql.contains("CROSS JOIN movement"));
    }

    private static String read(String file) throws IOException {
        return Files.readString(Path.of(
                "src/main/resources/sql/inventory/" + file
        ));
    }
}
