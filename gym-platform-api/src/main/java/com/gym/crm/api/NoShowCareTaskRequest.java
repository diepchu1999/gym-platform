package com.gym.crm.api;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NoShowCareTaskRequest(
        UUID sourceEventId,
        long bookingId,
        String bookingCode,
        long branchId,
        long memberId,
        OffsetDateTime dueAt
) {
    public NoShowCareTaskRequest {
        if (sourceEventId == null) {
            throw new IllegalArgumentException("sourceEventId is required");
        }
        if (bookingId <= 0 || branchId <= 0 || memberId <= 0) {
            throw new IllegalArgumentException("bookingId, branchId and memberId must be positive");
        }
        bookingCode = requireText(bookingCode, "bookingCode", 40);
        if (dueAt == null) {
            throw new IllegalArgumentException("dueAt is required");
        }
    }

    private static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(field + " must not exceed " + maxLength + " characters");
        }
        return normalized;
    }
}
