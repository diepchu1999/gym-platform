package com.gym.payment.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class InventorySaleOrderSqlContractTests {
    @Test
    void saleOrderMovesToPendingPaymentOnlyWithConsistentServerPricedItems()
            throws IOException {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/payment/"
                        + "move_inventory_sale_order_draft_to_pending_payment.sql"
        ));

        assertTrue(sql.contains("order_type IN ('POS_PRODUCT', 'PANTRY')"));
        assertTrue(sql.contains("status = 'DRAFT'"));
        assertTrue(sql.contains("total_amount ="));
        assertTrue(sql.contains("SUM(line_amount)"));
        assertTrue(sql.contains("line_amount <> item.unit_price * item.quantity"));
        assertTrue(sql.contains("item.item_type <> 'PRODUCT'"));
        assertTrue(sql.contains("item.item_type <> 'PANTRY'"));
    }
}
