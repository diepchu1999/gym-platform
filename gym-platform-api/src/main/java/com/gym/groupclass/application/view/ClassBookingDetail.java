package com.gym.groupclass.application.view;

import com.gym.groupclass.domain.ClassAttendanceStatus;

import java.time.OffsetDateTime;

public record ClassBookingDetail(
        String bookingCode,
        String sessionCode,
        String memberCode,
        String memberName,
        String classPassCode,
        String entitlementType,
        ClassAttendanceStatus attendanceStatus,
        OffsetDateTime entitlementRestoredAt,
        OffsetDateTime createdAt
) {
}
