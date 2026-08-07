package com.gym.groupclass.domain;

import java.time.OffsetDateTime;
import java.util.Objects;

public record ClassPass(
        long id,
        String code,
        long memberId,
        Long classTypeScope,
        int totalSessions,
        int remainingSessions,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        ClassPassStatus status
) {
    public ClassPass {
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive");
        }
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(status, "status");
    }
}
