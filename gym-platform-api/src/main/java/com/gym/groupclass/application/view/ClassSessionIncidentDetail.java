package com.gym.groupclass.application.view;

import java.time.OffsetDateTime;

public record ClassSessionIncidentDetail(
        String incidentCode,
        String classSessionCode,
        String reason,
        int affectedBookings,
        int cancelledUnarrivedBookings,
        boolean replayed,
        OffsetDateTime occurredAt
) {
}
