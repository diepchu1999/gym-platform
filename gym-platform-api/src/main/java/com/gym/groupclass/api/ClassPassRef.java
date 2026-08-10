package com.gym.groupclass.api;

import java.time.OffsetDateTime;

public record ClassPassRef(
        long id,
        String code,
        long memberId,
        int totalSessions,
        int remainingSessions,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        String status,
        long sourceOrderId
) {
}
