package com.gym.equipment.adapter.in.rest.admin.response;

import com.gym.equipment.application.view.EquipmentAssetDetail;
import com.gym.equipment.domain.EquipmentStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record EquipmentAssetResponse(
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
    public static EquipmentAssetResponse fromDomain(EquipmentAssetDetail detail) {
        return new EquipmentAssetResponse(
                detail.assetCode(),
                detail.name(),
                detail.category(),
                detail.branchCode(),
                detail.branchName(),
                detail.roomCode(),
                detail.roomName(),
                detail.area(),
                detail.status(),
                detail.purchaseDate(),
                detail.supplier(),
                detail.nextMaintenanceDate(),
                detail.qrCode(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
