package com.gym.notification.api;

import java.time.OffsetDateTime;
import java.util.Map;

public record NotificationRequest(
        String branchCode,
        String memberCode,
        NotificationChannel channel,
        String templateCode,
        Map<String, ?> payload,
        OffsetDateTime scheduledAt
) {
    public NotificationRequest {
        branchCode = requireText(branchCode, "branchCode", 30);
        memberCode = optionalText(memberCode, "memberCode", 40);
        if (channel == null) {
            throw new IllegalArgumentException("channel is required");
        }
        templateCode = requireText(templateCode, "templateCode", 60);
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }

    private static String requireText(String value, String field, int maxLength) {
        String normalized = optionalText(value, field, maxLength);
        if (normalized == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        return normalized;
    }

    private static String optionalText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    field + " must not exceed " + maxLength + " characters"
            );
        }
        return normalized;
    }
}
