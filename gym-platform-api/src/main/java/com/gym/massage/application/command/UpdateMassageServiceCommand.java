package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record UpdateMassageServiceCommand(
        String serviceCode,
        String name,
        int durationMinutes,
        BigDecimal price,
        String currency,
        boolean active,
        String keycloakUserId
) {
    public static UpdateMassageServiceCommand from(
            String serviceCode,
            String name,
            Integer durationMinutes,
            BigDecimal price,
            String currency,
            Boolean active,
            String keycloakUserId
    ) {
        return new UpdateMassageServiceCommand(
                Validations.requireText(serviceCode, "serviceCode"),
                MassageCommandValidation.requireServiceName(name),
                Validations.requirePositive(durationMinutes, "durationMinutes"),
                MassageCommandValidation.requirePrice(price),
                MassageCommandValidation.currencyOrVnd(currency),
                Validations.requireNonNull(active, "active"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
