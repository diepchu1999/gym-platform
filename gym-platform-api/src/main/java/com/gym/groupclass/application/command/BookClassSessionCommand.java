package com.gym.groupclass.application.command;

import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Validations;

public record BookClassSessionCommand(
        String sessionCode,
        String memberCode,
        String classPassCode,
        String keycloakUserId
) {
    public static BookClassSessionCommand from(
            String sessionCode,
            String memberCode,
            String classPassCode,
            String keycloakUserId
    ) {
        return new BookClassSessionCommand(
                Validations.requireText(sessionCode, "sessionCode"),
                Validations.requireText(memberCode, "memberCode"),
                QueryParams.filterOrNull(classPassCode),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    public boolean usesTrialEntitlement() {
        return classPassCode == null;
    }
}
