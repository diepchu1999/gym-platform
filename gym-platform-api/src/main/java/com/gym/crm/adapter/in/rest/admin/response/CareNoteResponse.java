package com.gym.crm.adapter.in.rest.admin.response;

import com.gym.crm.application.view.CareNoteDetail;

import java.time.OffsetDateTime;

public record CareNoteResponse(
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
    public static CareNoteResponse fromDomain(CareNoteDetail detail) {
        return new CareNoteResponse(
                detail.noteCode(), detail.branchCode(), detail.memberCode(), detail.memberName(),
                detail.authorEmployeeCode(), detail.authorName(), detail.noteType(), detail.note(),
                detail.createdAt()
        );
    }
}
