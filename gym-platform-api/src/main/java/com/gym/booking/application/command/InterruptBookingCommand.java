package com.gym.booking.application.command;

import com.gym.booking.domain.BookingInterruptionReason;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record InterruptBookingCommand(
        String bookingCode,
        BookingInterruptionReason reason,
        String keycloakUserId
) {
    public static InterruptBookingCommand from(
            String bookingCode,
            String reason,
            String keycloakUserId
    ) {
        return new InterruptBookingCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Enums.requireStrict(
                        BookingInterruptionReason.class,
                        "reason",
                        reason
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
