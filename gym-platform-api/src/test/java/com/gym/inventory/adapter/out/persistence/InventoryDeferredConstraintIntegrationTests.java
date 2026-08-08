package com.gym.inventory.adapter.out.persistence;

import com.gym.shared.api.ApiResponse;
import com.gym.shared.error.RestExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class InventoryDeferredConstraintIntegrationTests {
    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private RestExceptionHandler exceptionHandler;

    @Test
    void deferredBatchInvariantReturnsActionableApiMessageAfterCommitFailure() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String branchCode = "BR-ERR-" + suffix;
        String sku = "SKU-ERR-" + suffix;
        long branchId = jdbc.queryForObject(
                """
                INSERT INTO branch.branch_branch(code, name)
                VALUES (?, 'Inventory constraint test branch')
                RETURNING id
                """,
                Long.class,
                branchCode
        );
        long productId = jdbc.queryForObject(
                """
                INSERT INTO inventory.product(sku, name, product_type, track_batch)
                VALUES (?, 'Inventory constraint test product', 'SUPPLEMENT', true)
                RETURNING id
                """,
                Long.class,
                sku
        );
        jdbc.update(
                """
                INSERT INTO inventory.inventory_stock(product_id, branch_id, quantity)
                VALUES (?, ?, 0)
                """,
                productId,
                branchId
        );

        try {
            Exception commitFailure = assertThrows(Exception.class, () ->
                    transactions.executeWithoutResult(ignored -> jdbc.update(
                            """
                            UPDATE inventory.inventory_stock
                            SET quantity = 1
                            WHERE product_id = ? AND branch_id = ?
                            """,
                            productId,
                            branchId
                    ))
            );

            ResponseEntity<ApiResponse<Void>> response =
                    exceptionHandler.handleGeneric(commitFailure);

            assertEquals(
                    HttpStatus.CONFLICT,
                    response.getStatusCode(),
                    () -> describe(commitFailure)
            );
            assertTrue(response.getBody().message().contains(sku));
            assertTrue(response.getBody().message().contains(branchCode));
            assertTrue(response.getBody().message().contains("does not match"));
            assertNotEquals("Data integrity violation", response.getBody().message());
        } finally {
            transactions.executeWithoutResult(ignored -> {
                jdbc.update(
                        "DELETE FROM inventory.inventory_stock "
                                + "WHERE product_id = ? AND branch_id = ?",
                        productId,
                        branchId
                );
                jdbc.update("DELETE FROM inventory.product WHERE id = ?", productId);
                jdbc.update("DELETE FROM branch.branch_branch WHERE id = ?", branchId);
            });
        }
    }

    private static String describe(Throwable exception) {
        StringBuilder description = new StringBuilder();
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            description.append(cause.getClass().getName())
                    .append(": ")
                    .append(cause.getMessage())
                    .append('\n');
        }
        return description.toString();
    }
}
