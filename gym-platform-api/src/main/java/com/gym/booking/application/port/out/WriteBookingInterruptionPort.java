package com.gym.booking.application.port.out;

import com.gym.booking.domain.BookingInterruptionApprovalStatus;
import com.gym.booking.domain.BookingInterruptionDecision;
import com.gym.booking.domain.BookingInterruptionReason;
import com.gym.booking.domain.BookingInterruptionResolution;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.RestorationEligibility;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface WriteBookingInterruptionPort {
    Optional<GuardedBooking> abort(
            String bookingCode,
            BookingStatus expectedStatus,
            OffsetDateTime interruptedAt
    );

    Optional<GuardedBooking> guardResourceReassignment(
            String bookingCode,
            BookingStatus expectedStatus,
            OffsetDateTime interruptedAt
    );

    int releaseActiveResource(
            long bookingId,
            BookingResource resource,
            OffsetDateTime releasedAt
    );

    InsertedInterruption insert(NewInterruption interruption);

    List<GroupInterruptedBooking> abortGroup(
            List<NewGroupInterruption> interruptions,
            String sourceGroupIncidentCode,
            long createdByStaffId,
            OffsetDateTime occurredAt
    );

    int review(
            String interruptionCode,
            String expectedStatus,
            String targetStatus,
            long reviewerStaffId,
            String reason,
            OffsetDateTime reviewedAt
    );

    record GuardedBooking(long id, String code, BookingStatus status) {
    }

    record NewInterruption(
            long bookingId,
            BookingInterruptionReason reason,
            BookingInterruptionResolution resolution,
            BookingInterruptionApprovalStatus approvalStatus,
            RestorationEligibility restoration,
            BookingResource previousResource,
            BookingResource replacementResource,
            long createdByStaffId,
            OffsetDateTime occurredAt,
            String sourceGroupIncidentCode
    ) {
    }

    record InsertedInterruption(String code, OffsetDateTime createdAt) {
    }

    record NewGroupInterruption(
            long bookingId,
            String bookingCode,
            BookingStatus expectedStatus,
            BookingInterruptionReason reason,
            BookingInterruptionDecision decision
    ) {
    }

    record GroupInterruptedBooking(
            long bookingId,
            String bookingCode,
            BookingStatus status,
            String interruptionCode,
            OffsetDateTime createdAt
    ) {
    }
}
