package com.gym.booking.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PendingPaymentBookingRequest(
        String bookingType,
        long memberId,
        long branchId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        List<BookingResourceRef> resources,
        String reservedQuotaType,
        BigDecimal reservedQuotaAmount,
        long staffActorId
) {
}
