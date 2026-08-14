package com.gym.booking.application.port.out;

import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingQuotaType;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface WriteBookingLifecyclePort {
    Optional<TransitionedBooking> markCheckedIn(String code, BookingStatus expectedStatus);

    Optional<TransitionedBooking> markInProgress(String code);

    Optional<TransitionedBooking> markCompleted(String code);

    int completeCheckedInBatch(
            List<String> bookingCodes,
            BookingType bookingType,
            long staffActorId
    );

    Optional<TransitionedBooking> markWaitingForCustomer(
            String code,
            OffsetDateTime deadline
    );

    Optional<TransitionedBooking> markNoShow(
            String code,
            BookingStatus expectedStatus,
            OffsetDateTime noShowAt,
            OffsetDateTime deadline
    );

    Optional<TransitionedBooking> cancel(
            String code,
            BookingStatus expectedStatus,
            BookingCancellationOrigin origin,
            String reason
    );

    int releaseResourceSlots(long bookingId, OffsetDateTime releasedAt);

    int releaseHeldHold(long bookingId);

    List<AutomatedBooking> expireOverlappingHolds(
            BookingPeriod period,
            List<BookingResource> resources,
            OffsetDateTime expiredAt,
            int batchSize
    );

    List<AutomatedBooking> expireNextHoldBatch(OffsetDateTime expiredAt, int batchSize);

    List<AutomatedBooking> markNextNoShowBatch(
            OffsetDateTime noShowAt,
            long lateArrivalSeconds,
            int batchSize
    );

    record TransitionedBooking(long id, String code, BookingStatus status) {
    }

    record AutomatedBooking(
            long id,
            String code,
            BookingType type,
            long memberId,
            long branchId,
            BookingStatus status,
            BookingPaymentStatus paymentStatus,
            BookingQuotaType usedQuotaType,
            BigDecimal usedQuotaAmount,
            OffsetDateTime startTime,
            OffsetDateTime endTime
    ) {
    }
}
