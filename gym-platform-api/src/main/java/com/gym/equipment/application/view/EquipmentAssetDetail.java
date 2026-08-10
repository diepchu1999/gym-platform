package com.gym.equipment.application.view;

import com.gym.equipment.domain.EquipmentStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record EquipmentAssetDetail(
        String assetCode,
        String name,
        String category,
        String branchCode,
        String branchName,
        String roomCode,
        String roomName,
        String area,
        EquipmentStatus status,
        LocalDate purchaseDate,
        String supplier,
        LocalDate nextMaintenanceDate,
        String qrCode,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
