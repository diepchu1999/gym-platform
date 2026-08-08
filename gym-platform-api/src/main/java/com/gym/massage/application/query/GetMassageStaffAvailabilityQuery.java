package com.gym.massage.application.query;

import com.gym.shared.validation.Validations;

public record GetMassageStaffAvailabilityQuery(
        String employeeCode,
        String branchCode,
        String keycloakUserId
) {
    public static GetMassageStaffAvailabilityQuery from(
            String employeeCode,
            String branchCode,
            String keycloakUserId
    ) {
        return new GetMassageStaffAvailabilityQuery(
                Validations.requireText(employeeCode, "employeeCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
