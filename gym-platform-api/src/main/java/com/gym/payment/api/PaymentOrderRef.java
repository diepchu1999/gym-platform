package com.gym.payment.api;

import java.math.BigDecimal;

public record PaymentOrderRef(
        long id,
        String code,
        long branchId,
        String status,
        BigDecimal totalAmount,
        String currency
) {
}
