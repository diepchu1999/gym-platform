package com.gym.groupclass.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClassAttendanceStatusTests {
    @Test
    void derivesAttendanceFromBookingAsTheSingleSourceOfTruth() {
        assertEquals(
                ClassAttendanceStatus.BOOKED,
                ClassAttendanceStatus.fromBookingStatus("CONFIRMED")
        );
        assertEquals(
                ClassAttendanceStatus.ATTENDED,
                ClassAttendanceStatus.fromBookingStatus("CHECKED_IN")
        );
        assertEquals(
                ClassAttendanceStatus.NO_SHOW,
                ClassAttendanceStatus.fromBookingStatus("NO_SHOW")
        );
        assertEquals(
                ClassAttendanceStatus.CANCELLED,
                ClassAttendanceStatus.fromBookingStatus("CANCELLED")
        );
    }

    @Test
    void treatsAbortedAsAttendedBecauseTheMemberStartedTheSession() {
        assertEquals(
                ClassAttendanceStatus.ATTENDED,
                ClassAttendanceStatus.fromBookingStatus("ABORTED")
        );
    }
}
