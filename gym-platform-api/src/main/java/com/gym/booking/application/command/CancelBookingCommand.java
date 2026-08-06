package com.gym.booking.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record CancelBookingCommand(
        String bookingCode,
        String reason,
        String keycloakUserId
) {
    private static final int REASON_MAX_LENGTH = 2000;

    public static CancelBookingCommand from(
            String bookingCode,
            String reason,
            String keycloakUserId
    ) {
        String normalizedReason = Validations.requireText(reason, "reason");
        if (normalizedReason.length() > REASON_MAX_LENGTH) {
            throw DomainException.validation("reason must not exceed 2000 characters");
        }
        return new CancelBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                normalizedReason,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
