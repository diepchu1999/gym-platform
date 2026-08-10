package com.gym.privateroom.domain;

import java.math.BigDecimal;

public record PrivateRoomPricingQuote(
        int quotaMinutes,
        int paidMinutes,
        BigDecimal paidAmount,
        String currency
) {
}
