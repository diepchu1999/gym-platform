package com.gym.groupclass.api;

import java.time.OffsetDateTime;

public record MemberClassPassEntitlementRef(
        String passCode,
        String classTypeCode,
        String classTypeName,
        int totalSessions,
        int remainingSessions,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        String status
) {
}
