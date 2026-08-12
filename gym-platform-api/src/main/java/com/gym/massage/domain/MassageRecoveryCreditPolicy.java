package com.gym.massage.domain;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;

public final class MassageRecoveryCreditPolicy {
    private static final int MAX_VALID_DAYS = 30;

    private MassageRecoveryCreditPolicy() {
    }

    public static OffsetDateTime expiresAt(
            OffsetDateTime approvedAt,
            OffsetDateTime sourceVipValidTo
    ) {
        if (approvedAt == null) {
            throw DomainException.validation("approvedAt is required");
        }
        OffsetDateTime thirtyDayLimit = approvedAt.plusDays(MAX_VALID_DAYS);
        if (sourceVipValidTo == null || sourceVipValidTo.isAfter(thirtyDayLimit)) {
            return thirtyDayLimit;
        }
        return sourceVipValidTo;
    }
}
