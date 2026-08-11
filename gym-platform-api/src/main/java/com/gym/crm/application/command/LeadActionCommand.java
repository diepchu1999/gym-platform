package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record LeadActionCommand(String leadCode, String keycloakUserId) {
    public static LeadActionCommand from(String leadCode, String keycloakUserId) {
        return new LeadActionCommand(
                CrmCommandValidation.required(leadCode, "leadCode", 30),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
