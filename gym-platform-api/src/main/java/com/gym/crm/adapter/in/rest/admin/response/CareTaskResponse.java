package com.gym.crm.adapter.in.rest.admin.response;

import com.gym.crm.application.view.CareTaskDetail;

import java.time.OffsetDateTime;

public record CareTaskResponse(
        String taskCode,
        String branchCode,
        String memberCode,
        String memberName,
        String leadCode,
        String taskType,
        String assignedEmployeeCode,
        String assignedStaffName,
        String relatedBookingCode,
        OffsetDateTime dueAt,
        String status,
        String result,
        String note,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static CareTaskResponse fromDomain(CareTaskDetail detail) {
        return new CareTaskResponse(
                detail.taskCode(), detail.branchCode(), detail.memberCode(), detail.memberName(),
                detail.leadCode(), detail.taskType().name(), detail.assignedEmployeeCode(),
                detail.assignedStaffName(), detail.relatedBookingCode(), detail.dueAt(),
                detail.status().name(), detail.result(),
                detail.note(), detail.createdAt(), detail.updatedAt()
        );
    }
}
