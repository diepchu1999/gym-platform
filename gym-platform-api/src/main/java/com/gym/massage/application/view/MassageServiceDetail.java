package com.gym.massage.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MassageServiceDetail(
        String code,
        String name,
        int durationMinutes,
        BigDecimal price,
        String currency,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
