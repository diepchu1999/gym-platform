package com.gym.payment.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

public record CustomerOrderItem(
        long id,
        long orderId,
        OrderItemType itemType,
        Long referenceId,
        String description,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineAmount,
        OffsetDateTime createdAt
) {
    public CustomerOrderItem {
        Objects.requireNonNull(itemType, "itemType");
        Objects.requireNonNull(unitPrice, "unitPrice");
        Objects.requireNonNull(lineAmount, "lineAmount");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
