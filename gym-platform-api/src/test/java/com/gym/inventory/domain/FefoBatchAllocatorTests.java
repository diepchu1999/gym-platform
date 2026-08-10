package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FefoBatchAllocatorTests {
    private static final LocalDate TODAY = LocalDate.of(2026, 8, 8);

    @Test
    void allocatesEarliestExpiryThenStableIdAndNullExpiryLast() {
        var allocations = FefoBatchAllocator.allocate(
                List.of(
                        batch(4, "NO-EXPIRY", null, 10),
                        batch(3, "LATER", TODAY.plusDays(10), 3),
                        batch(2, "EARLY-B", TODAY.plusDays(2), 4),
                        batch(1, "EARLY-A", TODAY.plusDays(2), 4)
                ),
                9,
                TODAY
        );

        assertEquals(List.of("EARLY-A", "EARLY-B", "LATER"), allocations.stream()
                .map(FefoBatchAllocator.Allocation::batchNo)
                .toList());
        assertEquals(List.of(4, 4, 1), allocations.stream()
                .map(FefoBatchAllocator.Allocation::quantity)
                .toList());
    }

    @Test
    void expiredStockDoesNotCountAsAvailable() {
        assertThrows(
                DomainException.class,
                () -> FefoBatchAllocator.allocate(
                        List.of(batch(1, "EXPIRED", TODAY.minusDays(1), 10)),
                        1,
                        TODAY
                )
        );
    }

    private static FefoBatchAllocator.AvailableBatch batch(
            long id,
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
        return new FefoBatchAllocator.AvailableBatch(
                id, batchNo, expiryDate, quantity
        );
    }
}
