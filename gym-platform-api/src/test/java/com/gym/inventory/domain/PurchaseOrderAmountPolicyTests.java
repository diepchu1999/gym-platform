package com.gym.inventory.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PurchaseOrderAmountPolicyTests {
    @Test
    void totalIsCalculatedFromServerSideLineAmounts() {
        assertEquals(
                new BigDecimal("350000.00"),
                PurchaseOrderAmountPolicy.total(List.of(
                        new BigDecimal("200000.00"),
                        new BigDecimal("150000.00")
                ))
        );
    }
}
