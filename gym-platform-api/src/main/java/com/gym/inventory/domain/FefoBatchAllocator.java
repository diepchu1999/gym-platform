package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class FefoBatchAllocator {
    private static final Comparator<AvailableBatch> FEFO = Comparator
            .comparing(
                    AvailableBatch::expiryDate,
                    Comparator.nullsLast(Comparator.naturalOrder())
            )
            .thenComparingLong(AvailableBatch::id);

    private FefoBatchAllocator() {
    }

    public static List<Allocation> allocate(
            List<AvailableBatch> batches,
            int requestedQuantity,
            LocalDate transactionDate
    ) {
        if (requestedQuantity <= 0) {
            throw DomainException.validation("quantity must be > 0");
        }
        List<Allocation> allocations = new ArrayList<>();
        int remaining = requestedQuantity;
        for (AvailableBatch batch : batches.stream().sorted(FEFO).toList()) {
            if (batch.quantity() <= 0
                    || !BatchExpiryPolicy.canIssue(batch.expiryDate(), transactionDate)) {
                continue;
            }
            int quantity = Math.min(batch.quantity(), remaining);
            allocations.add(new Allocation(
                    batch.id(),
                    batch.batchNo(),
                    batch.expiryDate(),
                    quantity
            ));
            remaining -= quantity;
            if (remaining == 0) {
                return List.copyOf(allocations);
            }
        }
        throw DomainException.conflict(
                "Insufficient non-expired batch stock: requested "
                        + requestedQuantity + ", available "
                        + (requestedQuantity - remaining)
        );
    }

    public record AvailableBatch(
            long id,
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
    }

    public record Allocation(
            long batchId,
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
    }
}
