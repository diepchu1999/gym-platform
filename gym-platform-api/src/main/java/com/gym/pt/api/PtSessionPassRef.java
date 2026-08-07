package com.gym.pt.api;

import java.time.OffsetDateTime;

public record PtSessionPassRef(
        long id,
        String code,
        long memberId,
        long trainerTierId,
        String trainerTierCode,
        int totalSessions,
        int remainingSessions,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        String status,
        long sourceOrderId
) {
}
