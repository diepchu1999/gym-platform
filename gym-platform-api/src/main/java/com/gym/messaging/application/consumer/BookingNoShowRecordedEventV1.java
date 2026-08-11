package com.gym.messaging.application.consumer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
record BookingNoShowRecordedEventV1(
        int eventVersion,
        String bookingCode,
        String bookingType,
        long memberId,
        long branchId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        OffsetDateTime noShowAt,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
    BookingNoShowRecordedEventV1 {
        EventContractValidations.requireVersionOne(eventVersion);
        bookingCode = EventContractValidations.requireText(bookingCode, "bookingCode");
        bookingType = EventContractValidations.requireText(bookingType, "bookingType");
        EventContractValidations.requirePositive(memberId, "memberId");
        EventContractValidations.requirePositive(branchId, "branchId");
        EventContractValidations.requirePeriod(startTime, endTime);
        if (noShowAt == null) {
            throw new IllegalArgumentException("noShowAt is required");
        }
    }
}
