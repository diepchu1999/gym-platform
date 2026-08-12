package com.gym.massage.api;

import java.time.LocalDate;

public record MemberMassageEntitlementRef(
        boolean vip,
        LocalDate weekStart,
        int totalFreeSessions,
        int usedFreeSessions,
        int remainingFreeSessions
) {
}
