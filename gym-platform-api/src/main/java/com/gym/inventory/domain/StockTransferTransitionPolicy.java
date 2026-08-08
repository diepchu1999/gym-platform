package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;

public final class StockTransferTransitionPolicy {
    private StockTransferTransitionPolicy() {
    }

    public static void requireCanDispatch(StockTransferStatus current) {
        require(current, StockTransferStatus.DRAFT, "dispatch");
    }

    public static void requireCanComplete(StockTransferStatus current) {
        require(current, StockTransferStatus.IN_TRANSIT, "complete");
    }

    public static void requireCanCancel(StockTransferStatus current) {
        if (current != StockTransferStatus.DRAFT
                && current != StockTransferStatus.IN_TRANSIT) {
            throw DomainException.conflict(
                    "Stock transfer cannot be cancelled from status " + current
            );
        }
    }

    private static void require(
            StockTransferStatus current,
            StockTransferStatus expected,
            String action
    ) {
        if (current != expected) {
            throw DomainException.conflict(
                    "Stock transfer cannot " + action + " from status " + current
            );
        }
    }
}
