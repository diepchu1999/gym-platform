package com.gym.crm.application.view;

import com.gym.crm.domain.CrmTicketPriority;
import com.gym.crm.domain.CrmTicketStatus;

import java.time.OffsetDateTime;

public record CrmTicketDetail(
        String ticketCode,
        String branchCode,
        String branchName,
        String memberCode,
        String memberName,
        String category,
        CrmTicketPriority priority,
        CrmTicketStatus status,
        String assignedEmployeeCode,
        String assignedStaffName,
        String description,
        String resolution,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
