package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;

import java.util.List;

public final class BatchStockInvariant {
    private BatchStockInvariant() {
    }

    public static void requireReceiptMatchesStockDelta(
            int stockDelta,
            List<Integer> batchDeltas
    ) {
        long batchTotal = batchDeltas.stream().mapToLong(Integer::longValue).sum();
        if (batchTotal != stockDelta) {
            throw DomainException.validation(
                    "Batch quantities must total " + stockDelta + ", but totaled " + batchTotal
            );
        }
    }
}
