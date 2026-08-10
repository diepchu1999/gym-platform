package com.gym.inventory.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockLevelPolicyTests {
    @Test
    void quantityAboveThresholdIsSufficient() {
        assertFalse(StockLevelPolicy.isLowStock(11, 10));
    }

    @Test
    void quantityBelowThresholdIsLow() {
        assertTrue(StockLevelPolicy.isLowStock(9, 10));
    }

    @Test
    void quantityExactlyAtThresholdIsLow() {
        assertTrue(StockLevelPolicy.isLowStock(10, 10));
    }
}
