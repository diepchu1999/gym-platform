package com.gym.booking.application.query;

import com.gym.shared.validation.Validations;

public record GetBookingQuery(String bookingCode, String keycloakUserId) {
    public static GetBookingQuery from(String bookingCode, String keycloakUserId) {
        return new GetBookingQuery(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
