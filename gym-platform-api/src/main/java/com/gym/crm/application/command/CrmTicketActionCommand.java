package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record CrmTicketActionCommand(String ticketCode, String keycloakUserId) {
    public static CrmTicketActionCommand from(String ticketCode, String keycloakUserId) {
        return new CrmTicketActionCommand(
                CrmCommandValidation.required(ticketCode, "ticketCode", 30),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
