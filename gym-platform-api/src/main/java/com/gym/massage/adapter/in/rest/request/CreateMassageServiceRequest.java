package com.gym.massage.adapter.in.rest.request;

import java.math.BigDecimal;

public record CreateMassageServiceRequest(
        String name,
        Integer durationMinutes,
        BigDecimal price,
        String currency
) {
}
