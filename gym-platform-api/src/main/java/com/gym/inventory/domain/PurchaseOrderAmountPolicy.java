package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;

import java.math.BigDecimal;
import java.util.Collection;

public final class PurchaseOrderAmountPolicy {
    private static final int PRECISION = 14;

    private PurchaseOrderAmountPolicy() {
    }

    public static BigDecimal total(Collection<BigDecimal> lineAmounts) {
        BigDecimal total = lineAmounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.precision() > PRECISION) {
            throw DomainException.validation("Purchase order total exceeds NUMERIC(14,2)");
        }
        return total;
    }
}
