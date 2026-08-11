package com.gym.crm.application.command;

import com.gym.crm.domain.CrmTicketPriority;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record CreateCrmTicketCommand(
        String branchCode,
        String memberCode,
        String category,
        CrmTicketPriority priority,
        String description,
        String keycloakUserId
) {
    public static CreateCrmTicketCommand from(
            String branchCode,
            String memberCode,
            String category,
            String priority,
            String description,
            String keycloakUserId
    ) {
        CrmTicketPriority parsedPriority = priority == null || priority.isBlank()
                ? CrmTicketPriority.MEDIUM
                : Enums.parseStrict(CrmTicketPriority.class, "priority", priority);
        return new CreateCrmTicketCommand(
                CrmCommandValidation.required(branchCode, "branchCode", 30),
                CrmCommandValidation.optional(memberCode, "memberCode", 40),
                CrmCommandValidation.required(category, "category", 60),
                parsedPriority,
                CrmCommandValidation.required(description, "description", 8_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
