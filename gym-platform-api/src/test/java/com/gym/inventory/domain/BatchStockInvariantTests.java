package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BatchStockInvariantTests {
    @Test
    void batchDeltasMustEqualAggregateStockDelta() {
        assertDoesNotThrow(() -> BatchStockInvariant.requireReceiptMatchesStockDelta(
                10, List.of(3, 7)
        ));
        assertThrows(
                DomainException.class,
                () -> BatchStockInvariant.requireReceiptMatchesStockDelta(
                        10, List.of(3, 6)
                )
        );
    }
}
