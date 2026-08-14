package com.gym.groupclass.application.query;

import com.gym.shared.validation.Validations;

public record GetMemberGroupClassEntitlementsQuery(
        String memberCode,
        String branchCode,
        String keycloakUserId
) {
    public static GetMemberGroupClassEntitlementsQuery from(
            String memberCode,
            String branchCode,
            String keycloakUserId
    ) {
        return new GetMemberGroupClassEntitlementsQuery(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
