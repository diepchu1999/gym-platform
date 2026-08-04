package com.gym.payment.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentAmountPolicyTests {
    @Test
    void acceptsNumericallyEqualAmountsWithTheSameCurrency() {
        BigDecimal result = PaymentAmountPolicy.requireExactMatch(
                new BigDecimal("100000.00"),
                "VND",
                new BigDecimal("100000"),
                "VND"
        );

        assertEquals(new BigDecimal("100000.00"), result);
    }

    @Test
    void rejectsAnAmountMismatch() {
        assertThrows(
                DomainException.class,
                () -> PaymentAmountPolicy.requireExactMatch(
                        new BigDecimal("100000.00"),
                        "VND",
                        new BigDecimal("99999.00"),
                        "VND"
                )
        );
    }

    @Test
    void rejectsACurrencyMismatch() {
        assertThrows(
                DomainException.class,
                () -> PaymentAmountPolicy.requireExactMatch(
                        new BigDecimal("100000.00"),
                        "VND",
                        new BigDecimal("100000.00"),
                        "USD"
                )
        );
    }
}
