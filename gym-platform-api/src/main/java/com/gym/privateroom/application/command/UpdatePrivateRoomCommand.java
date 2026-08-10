package com.gym.privateroom.application.command;

import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record UpdatePrivateRoomCommand(
        String privateRoomCode,
        String name,
        Integer capacity,
        BigDecimal hourlyPrice,
        String currency,
        String keycloakUserId
) {
    public static UpdatePrivateRoomCommand from(
            String privateRoomCode,
            String name,
            Integer capacity,
            BigDecimal hourlyPrice,
            String currency,
            String keycloakUserId
    ) {
        return new UpdatePrivateRoomCommand(
                Validations.requireText(privateRoomCode, "privateRoomCode"),
                PrivateRoomCommandValidation.requireName(name),
                Validations.optionalNonNegative(capacity, "capacity"),
                PrivateRoomCommandValidation.requireHourlyPrice(hourlyPrice),
                PrivateRoomCommandValidation.currencyOrVnd(currency),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
