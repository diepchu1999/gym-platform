package com.gym.equipment.application.command;

import com.gym.shared.validation.Validations;

import java.time.LocalDate;

public record UpdateEquipmentAssetCommand(
        String assetCode,
        String name,
        String category,
        String roomCode,
        String area,
        LocalDate purchaseDate,
        String supplier,
        LocalDate nextMaintenanceDate,
        String qrCode,
        String keycloakUserId
) {
    public static UpdateEquipmentAssetCommand from(
            String assetCode,
            String name,
            String category,
            String roomCode,
            String area,
            LocalDate purchaseDate,
            String supplier,
            LocalDate nextMaintenanceDate,
            String qrCode,
            String keycloakUserId
    ) {
        return new UpdateEquipmentAssetCommand(
                EquipmentCommandValidation.requiredText(assetCode, "assetCode", 40),
                EquipmentCommandValidation.requiredText(name, "name", 150),
                EquipmentCommandValidation.optionalText(category, "category", 60),
                EquipmentCommandValidation.optionalText(roomCode, "roomCode", 40),
                EquipmentCommandValidation.optionalText(area, "area", 60),
                purchaseDate,
                EquipmentCommandValidation.optionalText(supplier, "supplier", 150),
                nextMaintenanceDate,
                EquipmentCommandValidation.optionalText(qrCode, "qrCode", 80),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
