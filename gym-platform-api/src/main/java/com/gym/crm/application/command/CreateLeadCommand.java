package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record CreateLeadCommand(
        String branchCode,
        String fullName,
        String phone,
        String email,
        String source,
        String interestedService,
        String assigneeEmployeeCode,
        OffsetDateTime nextFollowUpAt,
        String keycloakUserId
) {
    public static CreateLeadCommand from(
            String branchCode,
            String fullName,
            String phone,
            String email,
            String source,
            String interestedService,
            String assigneeEmployeeCode,
            OffsetDateTime nextFollowUpAt,
            String keycloakUserId
    ) {
        return new CreateLeadCommand(
                CrmCommandValidation.required(branchCode, "branchCode", 30),
                CrmCommandValidation.required(fullName, "fullName", 150),
                CrmCommandValidation.optional(phone, "phone", 20),
                CrmCommandValidation.optional(email, "email", 255),
                CrmCommandValidation.optional(source, "source", 60),
                CrmCommandValidation.optional(interestedService, "interestedService", 60),
                CrmCommandValidation.optional(assigneeEmployeeCode, "assigneeEmployeeCode", 40),
                nextFollowUpAt,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
