package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record ConvertLeadCommand(String leadCode, String memberCode, String keycloakUserId) {
    public static ConvertLeadCommand from(
            String leadCode,
            String memberCode,
            String keycloakUserId
    ) {
        return new ConvertLeadCommand(
                CrmCommandValidation.required(leadCode, "leadCode", 30),
                CrmCommandValidation.required(memberCode, "memberCode", 40),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
