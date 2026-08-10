package com.gym.equipment.adapter.in.rest.admin.request;

import java.time.LocalDate;

public record UpdateEquipmentAssetRequest(
        String name,
        String category,
        String roomCode,
        String area,
        LocalDate purchaseDate,
        String supplier,
        LocalDate nextMaintenanceDate,
        String qrCode
) {
}
