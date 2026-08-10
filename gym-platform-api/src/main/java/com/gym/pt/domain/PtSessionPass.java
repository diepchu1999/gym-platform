package com.gym.pt.domain;

import java.time.OffsetDateTime;

public record PtSessionPass(
        long id,
        String code,
        long memberId,
        long trainerTierScopeId,
        String trainerTierCode,
        String trainerTierName,
        int totalSessions,
        int remainingSessions,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        PtSessionPassStatus status
) {
}
