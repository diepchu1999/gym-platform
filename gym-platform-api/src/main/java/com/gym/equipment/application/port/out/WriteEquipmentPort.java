package com.gym.equipment.application.port.out;

import com.gym.equipment.domain.EquipmentStatus;
import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceReporterType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public interface WriteEquipmentPort {
    InsertedResource createAsset(NewEquipmentAsset asset);

    int updateAsset(EquipmentAssetUpdate asset);

    int changeOperationalStatus(
            String assetCode,
            EquipmentStatus expected,
            EquipmentStatus target
    );

    int markBroken(String assetCode, EquipmentStatus expected);

    int markUnderMaintenance(String assetCode, EquipmentStatus expected);

    int markResolved(
            String assetCode,
            EquipmentStatus target,
            EquipmentStatus expected
    );

    InsertedResource createTicket(NewMaintenanceTicket ticket);

    int assignTicket(String ticketCode, long assigneeStaffId);

    int startTicket(String ticketCode);

    int waitForCustomer(String ticketCode);

    int resolveTicket(
            String ticketCode,
            String resolution,
            BigDecimal cost,
            OffsetDateTime resolvedAt
    );

    int closeTicket(String ticketCode);

    void addHistory(NewMaintenanceHistory history);

    record NewEquipmentAsset(
            String name,
            String category,
            long branchId,
            Long roomId,
            String area,
            LocalDate purchaseDate,
            String supplier,
            LocalDate nextMaintenanceDate,
            String qrCode
    ) {
    }

    record EquipmentAssetUpdate(
            String assetCode,
            String name,
            String category,
            Long roomId,
            String area,
            LocalDate purchaseDate,
            String supplier,
            LocalDate nextMaintenanceDate,
            String qrCode
    ) {
    }

    record NewMaintenanceTicket(
            long equipmentId,
            long branchId,
            MaintenanceReporterType reporterType,
            long reportedBy,
            long enteredByStaffId,
            String issueDescription,
            String imageKey,
            MaintenancePriority priority
    ) {
    }

    record NewMaintenanceHistory(
            long equipmentId,
            Long ticketId,
            String action,
            String note,
            BigDecimal cost,
            long performedBy,
            OffsetDateTime performedAt
    ) {
    }

    record InsertedResource(long id, String code) {
    }
}
