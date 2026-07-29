package com.gym.kyc.application.query;

import com.gym.shared.validation.Validations;

public record ListMemberKycRequestsQuery(String memberCode, String keycloakUserId) {
    public static ListMemberKycRequestsQuery from(String memberCode, String keycloakUserId) {
        return new ListMemberKycRequestsQuery(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
