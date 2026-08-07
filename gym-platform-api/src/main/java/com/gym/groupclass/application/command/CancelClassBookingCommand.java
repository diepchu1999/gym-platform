package com.gym.groupclass.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record CancelClassBookingCommand(
        String bookingCode,
        String reason,
        CancellationOrigin origin,
        String keycloakUserId
) {
    private static final int REASON_MAX_LENGTH = 2000;

    public static CancelClassBookingCommand from(
            String bookingCode,
            String reason,
            CancellationOrigin origin,
            String keycloakUserId
    ) {
        String normalizedReason = Validations.requireText(reason, "reason");
        if (normalizedReason.length() > REASON_MAX_LENGTH) {
            throw DomainException.validation("reason must not exceed 2000 characters");
        }
        return new CancelClassBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                normalizedReason,
                origin,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    public enum CancellationOrigin {
        MEMBER,
        GYM
    }
}
