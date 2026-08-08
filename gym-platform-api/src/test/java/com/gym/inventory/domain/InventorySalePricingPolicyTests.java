package com.gym.inventory.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InventorySalePricingPolicyTests {
    @Test
    void calculatesServerSideLineAndOrderTotals() {
        BigDecimal first = InventorySalePricingPolicy.lineAmount(
                new BigDecimal("12500.00"), 2
        );
        BigDecimal second = InventorySalePricingPolicy.lineAmount(
                new BigDecimal("7000.00"), 1
        );

        assertEquals(new BigDecimal("25000.00"), first);
        assertEquals(
                new BigDecimal("32000.00"),
                InventorySalePricingPolicy.totalAmount(List.of(first, second))
        );
    }
}
