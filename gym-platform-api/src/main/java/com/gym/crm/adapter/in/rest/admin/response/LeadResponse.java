package com.gym.crm.adapter.in.rest.admin.response;

import com.gym.crm.application.view.LeadDetail;

import java.time.OffsetDateTime;

public record LeadResponse(
        String code,
        String branchCode,
        String branchName,
        String fullName,
        String phone,
        String email,
        String source,
        String interestedService,
        String status,
        String assignedEmployeeCode,
        String assignedStaffName,
        OffsetDateTime nextFollowUpAt,
        String convertedMemberCode,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static LeadResponse fromDomain(LeadDetail detail) {
        return new LeadResponse(
                detail.code(), detail.branchCode(), detail.branchName(), detail.fullName(),
                detail.phone(), detail.email(), detail.source(), detail.interestedService(),
                detail.status().name(), detail.assignedEmployeeCode(), detail.assignedStaffName(),
                detail.nextFollowUpAt(), detail.convertedMemberCode(), detail.createdAt(),
                detail.updatedAt()
        );
    }
}
