package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StockTransferTransitionPolicyTests {
    @Test
    void lifecycleOnlyAllowsGuardedForwardTransitions() {
        assertDoesNotThrow(() -> StockTransferTransitionPolicy.requireCanDispatch(
                StockTransferStatus.DRAFT
        ));
        assertDoesNotThrow(() -> StockTransferTransitionPolicy.requireCanComplete(
                StockTransferStatus.IN_TRANSIT
        ));
        assertThrows(
                DomainException.class,
                () -> StockTransferTransitionPolicy.requireCanComplete(
                        StockTransferStatus.COMPLETED
                )
        );
    }

    @Test
    void completedTransferCannotBeCancelled() {
        assertDoesNotThrow(() -> StockTransferTransitionPolicy.requireCanCancel(
                StockTransferStatus.DRAFT
        ));
        assertDoesNotThrow(() -> StockTransferTransitionPolicy.requireCanCancel(
                StockTransferStatus.IN_TRANSIT
        ));
        assertThrows(
                DomainException.class,
                () -> StockTransferTransitionPolicy.requireCanCancel(
                        StockTransferStatus.COMPLETED
                )
        );
    }
}
