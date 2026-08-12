package com.gym.groupclass.api;

import java.time.OffsetDateTime;

public record GroupClassIncidentRef(
        long id,
        String incidentCode,
        long classSessionId,
        String classSessionCode,
        long branchId,
        String reason,
        long createdByStaffId,
        OffsetDateTime occurredAt
) {
}
