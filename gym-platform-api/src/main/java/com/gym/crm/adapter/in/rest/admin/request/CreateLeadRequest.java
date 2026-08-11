package com.gym.crm.adapter.in.rest.admin.request;

import java.time.OffsetDateTime;

public record CreateLeadRequest(
        String branchCode,
        String fullName,
        String phone,
        String email,
        String source,
        String interestedService,
        String assigneeEmployeeCode,
        OffsetDateTime nextFollowUpAt
) {
}
