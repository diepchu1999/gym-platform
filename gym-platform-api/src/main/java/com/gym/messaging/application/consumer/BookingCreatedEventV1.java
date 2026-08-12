package com.gym.messaging.application.consumer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
record BookingCreatedEventV1(
        int eventVersion,
        String bookingCode,
        String bookingType,
        String status,
        long memberId,
        long branchId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        OffsetDateTime createdAt
) {
    BookingCreatedEventV1 {
        EventContractValidations.requireVersionOne(eventVersion);
        bookingCode = EventContractValidations.requireText(bookingCode, "bookingCode");
        bookingType = EventContractValidations.requireText(bookingType, "bookingType");
        status = EventContractValidations.requireText(status, "status");
        EventContractValidations.requirePositive(memberId, "memberId");
        EventContractValidations.requirePositive(branchId, "branchId");
        EventContractValidations.requirePeriod(startTime, endTime);
        if (createdAt == null) {
            throw new IllegalArgumentException("createdAt is required");
        }
    }
}
