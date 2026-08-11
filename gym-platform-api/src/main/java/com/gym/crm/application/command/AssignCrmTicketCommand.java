package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record AssignCrmTicketCommand(
        String ticketCode,
        String assigneeEmployeeCode,
        String keycloakUserId
) {
    public static AssignCrmTicketCommand from(
            String ticketCode,
            String assigneeEmployeeCode,
            String keycloakUserId
    ) {
        return new AssignCrmTicketCommand(
                CrmCommandValidation.required(ticketCode, "ticketCode", 30),
                CrmCommandValidation.required(assigneeEmployeeCode, "assigneeEmployeeCode", 40),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
