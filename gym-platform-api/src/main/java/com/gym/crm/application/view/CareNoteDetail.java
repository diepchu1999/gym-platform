package com.gym.crm.application.view;

import java.time.OffsetDateTime;

public record CareNoteDetail(
        String noteCode,
        String branchCode,
        String memberCode,
        String memberName,
        String authorEmployeeCode,
        String authorName,
        String noteType,
        String note,
        OffsetDateTime createdAt
) {
}
