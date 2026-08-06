package com.gym.booking.application.command;

import com.gym.shared.validation.Validations;

public record BookingActionCommand(String bookingCode, String keycloakUserId) {
    public static BookingActionCommand from(String bookingCode, String keycloakUserId) {
        return new BookingActionCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
