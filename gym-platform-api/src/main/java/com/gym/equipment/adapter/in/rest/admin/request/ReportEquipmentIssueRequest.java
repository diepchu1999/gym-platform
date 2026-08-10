package com.gym.equipment.adapter.in.rest.admin.request;

public record ReportEquipmentIssueRequest(
        String issueDescription,
        String priority,
        String imageKey
) {
}
