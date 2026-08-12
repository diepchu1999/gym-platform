package com.gym.crm.application.view;

import com.gym.crm.domain.CareTaskStatus;
import com.gym.crm.domain.CareTaskType;

import java.time.OffsetDateTime;

public record CareTaskDetail(
        String taskCode,
        String branchCode,
        String memberCode,
        String memberName,
        String leadCode,
        CareTaskType taskType,
        String assignedEmployeeCode,
        String assignedStaffName,
        String relatedBookingCode,
        OffsetDateTime dueAt,
        CareTaskStatus status,
        String result,
        String note,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
