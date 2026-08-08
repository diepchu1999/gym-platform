package com.gym.equipment.application.port.out;

import com.gym.equipment.domain.EquipmentStatus;
import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.equipment.domain.MaintenanceTicketStatus;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface ReadEquipmentPort {
    Optional<EquipmentAssetSource> findAssetByCode(String assetCode);

    PageResponse<EquipmentAssetSource> searchAssets(AssetSearchCriteria criteria);

    Optional<MaintenanceTicketSource> findTicketByCode(String ticketCode);

    PageResponse<MaintenanceTicketSource> searchTickets(TicketSearchCriteria criteria);

    PageResponse<MaintenanceHistorySource> searchHistory(HistorySearchCriteria criteria);

    record AssetSearchCriteria(
            long branchId,
            String keyword,
            String category,
            EquipmentStatus status,
            Long roomId,
            int pageIndex,
            int size
    ) {
    }

    record TicketSearchCriteria(
            long branchId,
            String keyword,
            String assetCode,
            MaintenanceTicketStatus status,
            MaintenancePriority priority,
            int pageIndex,
            int size
    ) {
    }

    record HistorySearchCriteria(
            long branchId,
            String assetCode,
            String ticketCode,
            int pageIndex,
            int size
    ) {
    }

    record EquipmentAssetSource(
            long id,
            String assetCode,
            String name,
            String category,
            long branchId,
            Long roomId,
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

    record MaintenanceTicketSource(
            long id,
            String ticketCode,
            long equipmentId,
            String assetCode,
            String assetName,
            long branchId,
            MaintenanceReporterType reporterType,
            long reportedBy,
            long enteredByStaffId,
            Long assignedTo,
            String issueDescription,
            String imageKey,
            MaintenanceTicketStatus status,
            MaintenancePriority priority,
            BigDecimal cost,
            String resolution,
            OffsetDateTime resolvedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            EquipmentStatus equipmentStatus
    ) {
    }

    record MaintenanceHistorySource(
            String assetCode,
            String ticketCode,
            String action,
            String note,
            BigDecimal cost,
            long performedBy,
            OffsetDateTime performedAt
    ) {
    }
}
