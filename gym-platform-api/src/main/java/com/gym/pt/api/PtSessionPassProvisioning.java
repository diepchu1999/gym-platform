package com.gym.pt.api;

import java.time.OffsetDateTime;

public interface PtSessionPassProvisioning {
    PtSessionPassRef activatePaidOrder(
            long memberId,
            long packagePlanId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    );
}
