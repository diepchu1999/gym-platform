package com.gym.crm.adapter.in.rest.admin.request;

import java.time.OffsetDateTime;

public record CreateCareTaskRequest(
        String branchCode,
        String memberCode,
        String leadCode,
        String taskType,
        String assigneeEmployeeCode,
        OffsetDateTime dueAt,
        String note
) {
}
