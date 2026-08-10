package com.gym.pt.application.query;

import com.gym.shared.validation.Validations;

public record GetTrainerProfileQuery(String trainerCode, String keycloakUserId) {
    public static GetTrainerProfileQuery from(String trainerCode, String keycloakUserId) {
        return new GetTrainerProfileQuery(
                Validations.requireText(trainerCode, "trainerCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
