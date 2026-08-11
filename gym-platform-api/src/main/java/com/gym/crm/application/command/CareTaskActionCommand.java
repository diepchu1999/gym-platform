package com.gym.crm.application.command;

import com.gym.shared.validation.Validations;

public record CareTaskActionCommand(String taskCode, String keycloakUserId) {
    public static CareTaskActionCommand from(String taskCode, String keycloakUserId) {
        return new CareTaskActionCommand(
                CrmCommandValidation.required(taskCode, "taskCode", 30),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
