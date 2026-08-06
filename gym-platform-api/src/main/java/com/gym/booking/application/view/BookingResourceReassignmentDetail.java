package com.gym.booking.application.view;

import com.gym.booking.domain.BookingInterruptionApprovalStatus;
import com.gym.booking.domain.BookingInterruptionReason;
import com.gym.booking.domain.BookingInterruptionResolution;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.RestorationEligibility;

import java.time.OffsetDateTime;

public record BookingResourceReassignmentDetail(
        String interruptionCode,
        String bookingCode,
        BookingStatus status,
        BookingInterruptionReason reason,
        BookingInterruptionResolution resolution,
        BookingInterruptionApprovalStatus approvalStatus,
        RestorationEligibility restoration,
        BookingResource previousResource,
        BookingResource replacementResource,
        BookingPeriod remainingPeriod,
        OffsetDateTime occurredAt
) {
}
