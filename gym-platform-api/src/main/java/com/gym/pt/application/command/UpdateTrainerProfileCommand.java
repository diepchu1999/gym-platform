package com.gym.pt.application.command;

import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record UpdateTrainerProfileCommand(
        String trainerCode,
        String trainerTierCode,
        String specialties,
        BigDecimal pricePerSession,
        String currency,
        TrainerProfileStatus status,
        String keycloakUserId
) {
    public static UpdateTrainerProfileCommand from(
            String trainerCode,
            String trainerTierCode,
            String specialties,
            BigDecimal pricePerSession,
            String currency,
            String status,
            String keycloakUserId
    ) {
        return new UpdateTrainerProfileCommand(
                Validations.requireText(trainerCode, "trainerCode"),
                Validations.requireText(trainerTierCode, "trainerTierCode"),
                TrainerProfileCommandValidation.optionalSpecialties(specialties),
                TrainerProfileCommandValidation.requireReferencePrice(pricePerSession),
                TrainerProfileCommandValidation.requireCurrency(currency),
                Enums.requireStrict(TrainerProfileStatus.class, "status", status),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
