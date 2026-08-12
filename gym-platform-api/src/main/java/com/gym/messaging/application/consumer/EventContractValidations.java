package com.gym.messaging.application.consumer;

import java.time.OffsetDateTime;

final class EventContractValidations {
    private EventContractValidations() {
    }

    static void requireVersionOne(int eventVersion) {
        if (eventVersion != 1) {
            throw new IllegalArgumentException("eventVersion must be 1");
        }
    }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
    }

    static void requirePeriod(OffsetDateTime start, OffsetDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("startTime and endTime must define a valid period");
        }
    }
}
