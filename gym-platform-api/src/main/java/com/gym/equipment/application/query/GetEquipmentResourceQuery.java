package com.gym.equipment.application.query;

import com.gym.shared.validation.Validations;

public record GetEquipmentResourceQuery(
        String code,
        String keycloakUserId
) {
    public static GetEquipmentResourceQuery from(String code, String keycloakUserId) {
        return new GetEquipmentResourceQuery(
                Validations.requireText(code, "code"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
