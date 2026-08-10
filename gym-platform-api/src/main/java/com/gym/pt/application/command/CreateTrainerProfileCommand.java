package com.gym.pt.application.command;

import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record CreateTrainerProfileCommand(
        String employeeCode,
        String branchCode,
        String trainerTierCode,
        String specialties,
        BigDecimal pricePerSession,
        String currency,
        String keycloakUserId
) {
    public static CreateTrainerProfileCommand from(
            String employeeCode,
            String branchCode,
            String trainerTierCode,
            String specialties,
            BigDecimal pricePerSession,
            String currency,
            String keycloakUserId
    ) {
        return new CreateTrainerProfileCommand(
                Validations.requireText(employeeCode, "employeeCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(trainerTierCode, "trainerTierCode"),
                TrainerProfileCommandValidation.optionalSpecialties(specialties),
                TrainerProfileCommandValidation.requireReferencePrice(pricePerSession),
                TrainerProfileCommandValidation.requireCurrency(currency),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
