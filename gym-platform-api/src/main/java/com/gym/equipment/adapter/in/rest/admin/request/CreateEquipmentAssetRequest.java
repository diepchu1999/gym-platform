package com.gym.equipment.adapter.in.rest.admin.request;

import java.time.LocalDate;

public record CreateEquipmentAssetRequest(
        String branchCode,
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
