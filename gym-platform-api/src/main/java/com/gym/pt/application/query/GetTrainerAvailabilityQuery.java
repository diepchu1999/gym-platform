package com.gym.pt.application.query;

import com.gym.shared.validation.Validations;

public record GetTrainerAvailabilityQuery(String trainerCode, String keycloakUserId) {
    public static GetTrainerAvailabilityQuery from(String trainerCode, String keycloakUserId) {
        return new GetTrainerAvailabilityQuery(
                Validations.requireText(trainerCode, "trainerCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
