package com.gym.groupclass.adapter.in.rest.response;

import com.gym.groupclass.application.view.ClassSessionIncidentDetail;

import java.time.OffsetDateTime;

public record ClassSessionIncidentResponse(
        String incidentCode,
        String classSessionCode,
        String reason,
        int affectedBookings,
        int cancelledUnarrivedBookings,
        boolean replayed,
        OffsetDateTime occurredAt
) {
    public static ClassSessionIncidentResponse fromDomain(ClassSessionIncidentDetail detail) {
        return new ClassSessionIncidentResponse(
                detail.incidentCode(),
                detail.classSessionCode(),
                detail.reason(),
                detail.affectedBookings(),
                detail.cancelledUnarrivedBookings(),
                detail.replayed(),
                detail.occurredAt()
        );
    }
}
