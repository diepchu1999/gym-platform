package com.gym.kyc.application.query;

import com.gym.shared.validation.Validations;

public record ListMemberStudentVerificationsQuery(String memberCode, String keycloakUserId) {
    public static ListMemberStudentVerificationsQuery from(String memberCode, String keycloakUserId) {
        return new ListMemberStudentVerificationsQuery(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
