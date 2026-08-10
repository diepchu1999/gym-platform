package com.gym.groupclass.adapter.in.rest.response;

import com.gym.groupclass.application.view.ClassBookingDetail;

import java.time.OffsetDateTime;

public record ClassBookingResponse(
        String bookingCode,
        String sessionCode,
        String memberCode,
        String memberName,
        String classPassCode,
        String entitlementType,
        String attendanceStatus,
        OffsetDateTime entitlementRestoredAt,
        OffsetDateTime createdAt
) {
    public static ClassBookingResponse fromDomain(ClassBookingDetail detail) {
        return new ClassBookingResponse(
                detail.bookingCode(),
                detail.sessionCode(),
                detail.memberCode(),
                detail.memberName(),
                detail.classPassCode(),
                detail.entitlementType(),
                detail.attendanceStatus().name(),
                detail.entitlementRestoredAt(),
                detail.createdAt()
        );
    }
}
