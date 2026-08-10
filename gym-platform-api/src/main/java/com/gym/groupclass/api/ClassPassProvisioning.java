package com.gym.groupclass.api;

import java.time.OffsetDateTime;

public interface ClassPassProvisioning {
    ClassPassRef activatePaidOrder(
            long memberId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    );
}
