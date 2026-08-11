package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record ResolveCrmTicketCommand(String ticketCode, String resolution, String keycloakUserId) {
    public static ResolveCrmTicketCommand from(
            String ticketCode,
            String resolution,
            String keycloakUserId
    ) {
        return new ResolveCrmTicketCommand(
                CrmCommandValidation.required(ticketCode, "ticketCode", 30),
                CrmCommandValidation.required(resolution, "resolution", 8_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
