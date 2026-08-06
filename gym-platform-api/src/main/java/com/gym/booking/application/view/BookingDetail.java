package com.gym.booking.application.view;

import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingQuotaType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record BookingDetail(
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
        BookingQuotaType usedQuotaType,
        BigDecimal usedQuotaAmount,
        BookingCancellationOrigin cancelledBy,
        String cancellationReason,
        OffsetDateTime customerConfirmationDeadline,
        OffsetDateTime noShowAt,
        List<BookingResourceDetail> resources,
        BookingHoldDetail hold,
        List<BookingEventDetail> events,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
