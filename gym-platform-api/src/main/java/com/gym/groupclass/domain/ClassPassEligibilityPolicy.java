package com.gym.groupclass.domain;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;

public final class ClassPassEligibilityPolicy {
    private ClassPassEligibilityPolicy() {
    }

    public static void requireConsumable(
            ClassPass pass,
            long memberId,
            long classTypeId,
            OffsetDateTime at
    ) {
        if (pass.memberId() != memberId) {
            throw DomainException.validation("Class pass does not belong to the member");
        }
        if (pass.status() != ClassPassStatus.ACTIVE) {
            throw DomainException.validation("Class pass is not active: " + pass.status());
        }
        if (pass.remainingSessions() <= 0) {
            throw DomainException.validation("Class pass has no remaining sessions");
        }
        if (pass.validFrom() != null && at.isBefore(pass.validFrom())) {
            throw DomainException.validation("Class pass is not valid yet");
        }
        if (pass.validTo() != null && !at.isBefore(pass.validTo())) {
            throw DomainException.validation("Class pass has expired");
        }
        if (pass.classTypeScope() != null && pass.classTypeScope() != classTypeId) {
            throw DomainException.validation("Class pass does not cover this class type");
        }
    }
}
