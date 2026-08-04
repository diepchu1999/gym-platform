package com.gym.payment.application.view;

import java.math.BigDecimal;

public record OrderItemDetail(
        String itemType,
        String referenceCode,
        String description,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineAmount
) {
}
