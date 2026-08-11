package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record CreateCareNoteCommand(
        String branchCode,
        String memberCode,
        String noteType,
        String note,
        String keycloakUserId
) {
    public static CreateCareNoteCommand from(
            String branchCode,
            String memberCode,
            String noteType,
            String note,
            String keycloakUserId
    ) {
        return new CreateCareNoteCommand(
                CrmCommandValidation.required(branchCode, "branchCode", 30),
                CrmCommandValidation.required(memberCode, "memberCode", 40),
                CrmCommandValidation.optional(noteType, "noteType", 40),
                CrmCommandValidation.required(note, "note", 8_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
