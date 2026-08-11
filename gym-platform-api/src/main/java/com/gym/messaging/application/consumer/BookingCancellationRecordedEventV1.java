package com.gym.messaging.application.consumer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
record BookingCancellationRecordedEventV1(
        int eventVersion,
        String bookingCode,
        String bookingType,
        long memberId,
        long branchId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String cancelledBy,
        String reason,
        OffsetDateTime cancelledAt,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
    BookingCancellationRecordedEventV1 {
        EventContractValidations.requireVersionOne(eventVersion);
        bookingCode = EventContractValidations.requireText(bookingCode, "bookingCode");
        bookingType = EventContractValidations.requireText(bookingType, "bookingType");
        EventContractValidations.requirePositive(memberId, "memberId");
        EventContractValidations.requirePositive(branchId, "branchId");
        EventContractValidations.requirePeriod(startTime, endTime);
        cancelledBy = EventContractValidations.requireText(cancelledBy, "cancelledBy");
        reason = EventContractValidations.requireText(reason, "reason");
        if (cancelledAt == null) {
            throw new IllegalArgumentException("cancelledAt is required");
        }
    }
}
