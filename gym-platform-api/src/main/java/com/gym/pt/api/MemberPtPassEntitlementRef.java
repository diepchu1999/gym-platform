package com.gym.pt.api;

import java.time.OffsetDateTime;

public record MemberPtPassEntitlementRef(
        String passCode,
        String trainerTierCode,
        String trainerTierName,
        int totalSessions,
        int remainingSessions,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        String status
) {
}
