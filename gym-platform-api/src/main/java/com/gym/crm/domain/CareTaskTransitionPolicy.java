package com.gym.crm.domain;

import com.gym.shared.error.DomainException;

public final class CareTaskTransitionPolicy {
    private CareTaskTransitionPolicy() {
    }

    public static void requireTransition(CareTaskStatus current, CareTaskStatus target) {
        boolean allowed = switch (current) {
            case OPEN -> target == CareTaskStatus.IN_PROGRESS
                    || target == CareTaskStatus.CANCELLED;
            case IN_PROGRESS -> target == CareTaskStatus.DONE
                    || target == CareTaskStatus.CANCELLED;
            case DONE, CANCELLED -> false;
        };
        if (!allowed) {
            throw DomainException.validation(
                    "CRM care task cannot transition from " + current + " to " + target
            );
        }
    }
}
