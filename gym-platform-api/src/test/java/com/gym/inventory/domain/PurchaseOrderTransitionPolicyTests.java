package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PurchaseOrderTransitionPolicyTests {
    @Test
    void draftCanBeOrdered() {
        assertDoesNotThrow(() -> PurchaseOrderTransitionPolicy.requireCanOrder(
                PurchaseOrderStatus.DRAFT
        ));
    }

    @Test
    void orderedCanBeReceived() {
        assertDoesNotThrow(() -> PurchaseOrderTransitionPolicy.requireCanReceive(
                PurchaseOrderStatus.ORDERED
        ));
    }

    @Test
    void receivedCannotBeReceivedAgain() {
        assertThrows(
                DomainException.class,
                () -> PurchaseOrderTransitionPolicy.requireCanReceive(
                        PurchaseOrderStatus.RECEIVED
                )
        );
    }
}
