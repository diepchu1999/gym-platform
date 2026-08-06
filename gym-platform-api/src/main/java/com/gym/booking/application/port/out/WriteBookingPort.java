package com.gym.booking.application.port.out;

import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingEventType;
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

public interface WriteBookingPort {
    InsertedBooking insert(NewBooking booking);

    void insertResourceSlots(long bookingId, BookingPeriod period, List<BookingResource> resources);

    void insertEvent(NewBookingEvent event);

    void insertHold(NewBookingHold hold);

    int consumeActiveHold(long bookingId, OffsetDateTime consumedAt);

    Optional<ConfirmedBooking> confirmAfterPayment(long bookingId);

    record NewBooking(
            BookingType type,
            long memberId,
            long branchId,
            BookingPeriod period,
            BookingStatus status,
            BookingPaymentStatus paymentStatus,
            BookingQuotaType usedQuotaType,
            BigDecimal usedQuotaAmount
    ) {
    }

    record InsertedBooking(long id, String code, OffsetDateTime createdAt) {
    }

    record NewBookingEvent(
            long bookingId,
            BookingEventType eventType,
            BookingActorType actorType,
            Long actorId,
            String note
    ) {
    }

    record NewBookingHold(long bookingId, OffsetDateTime expiresAt) {
    }

    record ConfirmedBooking(long id, String code, BookingStatus status) {
    }
}
