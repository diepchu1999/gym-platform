package com.gym.equipment.application.command;

import com.gym.equipment.domain.EquipmentStatus;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record ChangeEquipmentStatusCommand(
        String assetCode,
        EquipmentStatus targetStatus,
        String note,
        String keycloakUserId
) {
    public static ChangeEquipmentStatusCommand from(
            String assetCode,
            String targetStatus,
            String note,
            String keycloakUserId
    ) {
        return new ChangeEquipmentStatusCommand(
                EquipmentCommandValidation.requiredText(assetCode, "assetCode", 40),
                Enums.requireStrict(EquipmentStatus.class, "status", targetStatus),
                EquipmentCommandValidation.optionalText(note, "note", 2_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
