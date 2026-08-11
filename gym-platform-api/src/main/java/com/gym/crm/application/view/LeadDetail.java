package com.gym.crm.application.view;

import com.gym.crm.domain.LeadStatus;

import java.time.OffsetDateTime;

public record LeadDetail(
        String code,
        String branchCode,
        String branchName,
        String fullName,
        String phone,
        String email,
        String source,
        String interestedService,
        LeadStatus status,
        String assignedEmployeeCode,
        String assignedStaffName,
        OffsetDateTime nextFollowUpAt,
        String convertedMemberCode,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
