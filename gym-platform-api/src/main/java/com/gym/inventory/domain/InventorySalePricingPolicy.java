package com.gym.inventory.domain;

import com.gym.shared.error.DomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

public final class InventorySalePricingPolicy {
    private static final int MONEY_PRECISION = 14;
    private static final int MONEY_SCALE = 2;

    private InventorySalePricingPolicy() {
    }

    public static BigDecimal lineAmount(BigDecimal unitPrice, int quantity) {
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw DomainException.validation("product.price must be >= 0");
        }
        if (quantity <= 0) {
            throw DomainException.validation("quantity must be > 0");
        }
        BigDecimal amount;
        try {
            amount = unitPrice.multiply(BigDecimal.valueOf(quantity))
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation(
                    "Sale line amount must have at most 2 decimal places"
            );
        }
        if (amount.precision() > MONEY_PRECISION) {
            throw DomainException.validation("Sale line amount exceeds NUMERIC(14,2)");
        }
        return amount;
    }

    public static BigDecimal totalAmount(Collection<BigDecimal> lineAmounts) {
        BigDecimal total = lineAmounts.stream()
                .reduce(BigDecimal.ZERO.setScale(MONEY_SCALE), BigDecimal::add);
        if (total.precision() > MONEY_PRECISION) {
            throw DomainException.validation("Sale total exceeds NUMERIC(14,2)");
        }
        return total;
    }
}
