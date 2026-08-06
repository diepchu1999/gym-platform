package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Set;

public final class BookingInterruptionPolicy {
    private static final Set<BookingStatus> INTERRUPTIBLE_STATUSES = EnumSet.of(
            BookingStatus.CHECKED_IN,
            BookingStatus.IN_PROGRESS
    );
    private BookingInterruptionPolicy() {
    }

    public static BookingInterruptionDecision evaluateAbort(
            Booking booking,
            BookingInterruptionReason reason,
            OffsetDateTime interruptedAt
    ) {
        requireOngoing(booking, interruptedAt);
        if (reason == null) {
            throw DomainException.validation("reason is required");
        }
        return switch (reason) {
            case STAFF_NEGLIGENCE_SERIOUS_INJURY, FACILITY_INCIDENT ->
                    new BookingInterruptionDecision(
                            BookingInterruptionResolution.REFUND_PENDING,
                            BookingInterruptionApprovalStatus.PENDING_APPROVAL,
                            RestorationEligibilityPolicy.evaluate(booking, true)
                    );
            case TRAINER_EMERGENCY -> new BookingInterruptionDecision(
                    BookingInterruptionResolution.COMPENSATION_PENDING,
                    BookingInterruptionApprovalStatus.NOT_REQUIRED,
                    RestorationEligibilityPolicy.evaluate(booking, false)
            );
            case CUSTOMER_REQUEST, OTHER -> new BookingInterruptionDecision(
                    BookingInterruptionResolution.NONE,
                    BookingInterruptionApprovalStatus.NOT_REQUIRED,
                    RestorationEligibilityPolicy.evaluate(booking, false)
            );
        };
    }

    public static BookingInterruptionDecision evaluateResourceReassignment(
            Booking booking,
            BookingInterruptionReason reason,
            OffsetDateTime interruptedAt
    ) {
        requireOngoing(booking, interruptedAt);
        if (reason == null) {
            throw DomainException.validation("reason is required");
        }
        if (reason != BookingInterruptionReason.TRAINER_EMERGENCY) {
            throw DomainException.validation(
                    "Resource reassignment is only valid for TRAINER_EMERGENCY"
            );
        }
        return new BookingInterruptionDecision(
                BookingInterruptionResolution.RESOURCE_REASSIGNED,
                BookingInterruptionApprovalStatus.NOT_REQUIRED,
                RestorationEligibilityPolicy.evaluate(booking, false)
        );
    }

    public static BookingPeriod remainingPeriod(
            Booking booking,
            OffsetDateTime interruptedAt
    ) {
        requireOngoing(booking, interruptedAt);
        return BookingPeriod.of(interruptedAt, booking.period().endTime());
    }

    private static void requireOngoing(Booking booking, OffsetDateTime interruptedAt) {
        if (booking == null) {
            throw DomainException.validation("booking is required");
        }
        if (interruptedAt == null) {
            throw DomainException.validation("interruptedAt is required");
        }
        if (!INTERRUPTIBLE_STATUSES.contains(booking.status())) {
            throw DomainException.conflict(
                    "Booking cannot be interrupted from status " + booking.status()
            );
        }
        if (interruptedAt.isBefore(booking.period().startTime())
                || !interruptedAt.isBefore(booking.period().endTime())) {
            throw DomainException.conflict("Booking is not currently in its service period");
        }
    }
}
