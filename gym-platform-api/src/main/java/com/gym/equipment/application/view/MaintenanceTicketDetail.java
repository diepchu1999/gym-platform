package com.gym.equipment.application.view;

import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.equipment.domain.MaintenanceTicketStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MaintenanceTicketDetail(
        String ticketCode,
        String assetCode,
        String assetName,
        String branchCode,
        String branchName,
        MaintenanceReporterType reporterType,
        String reporterCode,
        String reporterName,
        String enteredByEmployeeCode,
        String enteredByName,
        String assignedToEmployeeCode,
        String assignedToName,
        String issueDescription,
        String imageKey,
        MaintenanceTicketStatus status,
        MaintenancePriority priority,
        BigDecimal cost,
        String resolution,
        OffsetDateTime resolvedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
