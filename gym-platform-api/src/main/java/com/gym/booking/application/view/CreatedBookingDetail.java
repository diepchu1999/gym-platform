package com.gym.booking.application.view;

import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;

import java.time.OffsetDateTime;
import java.util.List;

public record CreatedBookingDetail(
        String bookingCode,
        BookingType bookingType,
        String memberCode,
        String branchCode,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        BookingStatus status,
        BookingPaymentStatus paymentStatus,
        List<BookingResource> resources,
        OffsetDateTime holdExpiresAt,
        OffsetDateTime createdAt
) {
}
