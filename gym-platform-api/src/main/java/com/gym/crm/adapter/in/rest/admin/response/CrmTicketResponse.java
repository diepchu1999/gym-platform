package com.gym.crm.adapter.in.rest.admin.response;

import com.gym.crm.application.view.CrmTicketDetail;

import java.time.OffsetDateTime;

public record CrmTicketResponse(
        String ticketCode,
        String branchCode,
        String branchName,
        String memberCode,
        String memberName,
        String category,
        String priority,
        String status,
        String assignedEmployeeCode,
        String assignedStaffName,
        String description,
        String resolution,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static CrmTicketResponse fromDomain(CrmTicketDetail detail) {
        return new CrmTicketResponse(
                detail.ticketCode(), detail.branchCode(), detail.branchName(), detail.memberCode(),
                detail.memberName(), detail.category(), detail.priority().name(), detail.status().name(),
                detail.assignedEmployeeCode(), detail.assignedStaffName(), detail.description(),
                detail.resolution(), detail.createdAt(), detail.updatedAt()
        );
    }
}
