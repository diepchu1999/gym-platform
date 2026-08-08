package com.gym.inventory.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.out.ReadInventoryConstraintContextPort;
import com.gym.inventory.application.port.out.ReadInventoryConstraintContextPort.ProductContext;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.error.RestExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventoryIntegrityViolationMessageResolverTests {
    @Test
    void deferredCommitViolationReturnsActionableBusinessCodes() {
        ReadInventoryConstraintContextPort contexts =
                mock(ReadInventoryConstraintContextPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        when(contexts.findProductContext(91L))
                .thenReturn(Optional.of(new ProductContext("SKU-000091")));
        when(branches.findRefById(17L))
                .thenReturn(Optional.of(new BranchRef(17L, "BR-HCM-01", "District 1", true)));

        InventoryIntegrityViolationMessageResolver resolver =
                new InventoryIntegrityViolationMessageResolver(contexts, branches);
        RestExceptionHandler handler = new RestExceptionHandler(List.of(resolver));
        DataIntegrityViolationException integrityViolation = new DataIntegrityViolationException(
                "Transaction commit failed",
                new SQLException(
                        "ERROR: Batch aggregate 4 differs from inventory stock 5 "
                                + "for product 91, branch 17\n"
                                + "Constraint: ck_batch_stock_consistency",
                        "23514"
                )
        );
        Exception commitWrapper = new IllegalStateException(
                "Commit exception",
                integrityViolation
        );

        ResponseEntity<ApiResponse<Void>> response = handler.handleGeneric(commitWrapper);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(
                "Batch stock 4 does not match aggregate stock 5 for product SKU-000091 "
                        + "at branch BR-HCM-01. Run inventory reconciliation before retrying.",
                response.getBody().message()
        );
        assertNotEquals("Data integrity violation", response.getBody().message());
    }
}
