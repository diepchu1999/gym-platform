package com.gym.privateroom.application.command;

import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record CreatePrivateRoomCommand(
        String branchCode,
        String branchRoomCode,
        String name,
        Integer capacity,
        BigDecimal hourlyPrice,
        String currency,
        String keycloakUserId
) {
    public static CreatePrivateRoomCommand from(
            String branchCode,
            String branchRoomCode,
            String name,
            Integer capacity,
            BigDecimal hourlyPrice,
            String currency,
            String keycloakUserId
    ) {
        return new CreatePrivateRoomCommand(
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(branchRoomCode, "branchRoomCode"),
                PrivateRoomCommandValidation.requireName(name),
                Validations.optionalNonNegative(capacity, "capacity"),
                PrivateRoomCommandValidation.requireHourlyPrice(hourlyPrice),
                PrivateRoomCommandValidation.currencyOrVnd(currency),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
