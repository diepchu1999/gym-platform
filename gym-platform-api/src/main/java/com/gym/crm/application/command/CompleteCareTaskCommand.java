package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record CompleteCareTaskCommand(String taskCode, String result, String keycloakUserId) {
    public static CompleteCareTaskCommand from(
            String taskCode,
            String result,
            String keycloakUserId
    ) {
        return new CompleteCareTaskCommand(
                CrmCommandValidation.required(taskCode, "taskCode", 30),
                CrmCommandValidation.required(result, "result", 4_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
