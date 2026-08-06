package com.gym.booking.application.view;

import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;

import java.time.OffsetDateTime;
import java.util.List;

public record BookingListItem(
        String bookingCode,
        BookingType bookingType,
        String memberCode,
        String memberName,
        String branchCode,
        String branchName,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        BookingStatus status,
        BookingPaymentStatus paymentStatus,
        List<BookingResourceDetail> resources,
        OffsetDateTime holdExpiresAt,
        OffsetDateTime createdAt
) {
}
