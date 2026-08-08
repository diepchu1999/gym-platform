package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;

public final class PurchaseOrderTransitionPolicy {
    private PurchaseOrderTransitionPolicy() {
    }

    public static void requireCanOrder(PurchaseOrderStatus status) {
        require(status, PurchaseOrderStatus.DRAFT, "order");
    }

    public static void requireCanReceive(PurchaseOrderStatus status) {
        require(status, PurchaseOrderStatus.ORDERED, "receive");
    }

    private static void require(
            PurchaseOrderStatus actual,
            PurchaseOrderStatus expected,
            String action
    ) {
        if (actual != expected) {
            throw DomainException.conflict(
                    "Purchase order cannot " + action + " from status " + actual
            );
        }
    }
}
