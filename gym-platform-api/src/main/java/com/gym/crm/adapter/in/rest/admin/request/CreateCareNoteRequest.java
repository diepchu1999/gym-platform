package com.gym.crm.adapter.in.rest.admin.request;

public record CreateCareNoteRequest(
        String branchCode,
        String memberCode,
        String noteType,
        String note
) {
}
