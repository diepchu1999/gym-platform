package com.gym.booking.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record ConfirmedBookingRequest(
        String bookingType,
        long memberId,
        long branchId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        List<BookingResourceRef> resources,
        String usedQuotaType,
        BigDecimal usedQuotaAmount,
        long staffActorId
) {
}
