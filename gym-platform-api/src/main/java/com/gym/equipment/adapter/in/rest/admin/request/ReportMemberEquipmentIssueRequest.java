package com.gym.equipment.adapter.in.rest.admin.request;

public record ReportMemberEquipmentIssueRequest(
        String memberCode,
        String issueDescription,
        String priority,
        String imageKey
) {
}
