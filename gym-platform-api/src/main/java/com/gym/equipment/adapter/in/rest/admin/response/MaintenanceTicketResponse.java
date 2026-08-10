package com.gym.equipment.adapter.in.rest.admin.response;

import com.gym.equipment.application.view.MaintenanceTicketDetail;
import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.equipment.domain.MaintenanceTicketStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MaintenanceTicketResponse(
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
    public static MaintenanceTicketResponse fromDomain(MaintenanceTicketDetail detail) {
        return new MaintenanceTicketResponse(
                detail.ticketCode(),
                detail.assetCode(),
                detail.assetName(),
                detail.branchCode(),
                detail.branchName(),
                detail.reporterType(),
                detail.reporterCode(),
                detail.reporterName(),
                detail.enteredByEmployeeCode(),
                detail.enteredByName(),
                detail.assignedToEmployeeCode(),
                detail.assignedToName(),
                detail.issueDescription(),
                detail.imageKey(),
                detail.status(),
                detail.priority(),
                detail.cost(),
                detail.resolution(),
                detail.resolvedAt(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
