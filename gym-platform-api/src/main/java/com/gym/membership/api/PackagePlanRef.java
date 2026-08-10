package com.gym.membership.api;

import java.math.BigDecimal;

public record PackagePlanRef(
        long id,
        String code,
        String name,
        String packageType,
        Integer durationDays,
        Integer totalSessions,
        BigDecimal price,
        String currency,
        boolean installmentAllowed,
        boolean studentOnly,
        boolean active
) {
}
