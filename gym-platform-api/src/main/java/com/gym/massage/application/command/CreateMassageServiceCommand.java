package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record CreateMassageServiceCommand(
        String name,
        int durationMinutes,
        BigDecimal price,
        String currency,
        String keycloakUserId
) {
    public static CreateMassageServiceCommand from(
            String name,
            Integer durationMinutes,
            BigDecimal price,
            String currency,
            String keycloakUserId
    ) {
        return new CreateMassageServiceCommand(
                MassageCommandValidation.requireServiceName(name),
                Validations.requirePositive(durationMinutes, "durationMinutes"),
                MassageCommandValidation.requirePrice(price),
                MassageCommandValidation.currencyOrVnd(currency),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
