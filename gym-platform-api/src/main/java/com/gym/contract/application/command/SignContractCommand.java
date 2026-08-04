package com.gym.contract.application.command;

import com.gym.shared.validation.Validations;

public record SignContractCommand(String contractCode, String keycloakUserId) {
    public static SignContractCommand from(String contractCode, String keycloakUserId) {
        return new SignContractCommand(
                Validations.requireText(contractCode, "contractCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
