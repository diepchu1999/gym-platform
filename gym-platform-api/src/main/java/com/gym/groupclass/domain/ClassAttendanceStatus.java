package com.gym.groupclass.domain;

import com.gym.shared.error.DomainException;

import java.util.Set;

public enum ClassAttendanceStatus {
    BOOKED,
    ATTENDED,
    NO_SHOW,
    CANCELLED;

    private static final Set<String> BOOKED_STATUSES = Set.of(
            "CONFIRMED",
            "WAITING_CUSTOMER_CONFIRMATION"
    );
    private static final Set<String> ATTENDED_STATUSES = Set.of(
            "CHECKED_IN",
            "IN_PROGRESS",
            "COMPLETED",
            "ABORTED"
    );
    private static final Set<String> CANCELLED_STATUSES = Set.of(
            "CANCELLED",
            "EXPIRED",
            "REFUNDED"
    );

    public static ClassAttendanceStatus fromBookingStatus(String bookingStatus) {
        if (BOOKED_STATUSES.contains(bookingStatus)) {
            return BOOKED;
        }
        if (ATTENDED_STATUSES.contains(bookingStatus)) {
            return ATTENDED;
        }
        if ("NO_SHOW".equals(bookingStatus)) {
            return NO_SHOW;
        }
        if (CANCELLED_STATUSES.contains(bookingStatus)) {
            return CANCELLED;
        }
        throw DomainException.conflict(
                "Unsupported booking status for class attendance: " + bookingStatus
        );
    }
}
