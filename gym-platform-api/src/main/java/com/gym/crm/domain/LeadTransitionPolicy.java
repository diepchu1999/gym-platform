package com.gym.crm.domain;

import com.gym.shared.error.DomainException;

public final class LeadTransitionPolicy {
    private LeadTransitionPolicy() {
    }

    public static void requireTransition(LeadStatus current, LeadStatus target) {
        boolean allowed = switch (current) {
            case NEW -> target == LeadStatus.CONTACTED || target == LeadStatus.LOST;
            case CONTACTED -> target == LeadStatus.INTERESTED || target == LeadStatus.LOST;
            case INTERESTED -> target == LeadStatus.VISITED || target == LeadStatus.LOST;
            case VISITED -> target == LeadStatus.TRIAL_REGISTERED || target == LeadStatus.LOST;
            case TRIAL_REGISTERED -> target == LeadStatus.CONVERTED || target == LeadStatus.LOST;
            case CONVERTED, LOST -> false;
        };
        if (!allowed) {
            throw DomainException.validation(
                    "CRM lead cannot transition from " + current + " to " + target
            );
        }
    }
}
