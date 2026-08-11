package com.gym.crm.domain;

import com.gym.shared.error.DomainException;

public final class CrmTicketTransitionPolicy {
    private CrmTicketTransitionPolicy() {
    }

    public static void requireTransition(CrmTicketStatus current, CrmTicketStatus target) {
        boolean allowed = switch (current) {
            case NEW -> target == CrmTicketStatus.ASSIGNED;
            case ASSIGNED -> target == CrmTicketStatus.IN_PROGRESS;
            case IN_PROGRESS -> target == CrmTicketStatus.WAITING_CUSTOMER
                    || target == CrmTicketStatus.RESOLVED;
            case WAITING_CUSTOMER -> target == CrmTicketStatus.IN_PROGRESS
                    || target == CrmTicketStatus.RESOLVED;
            case RESOLVED -> target == CrmTicketStatus.CLOSED;
            case CLOSED -> false;
        };
        if (!allowed) {
            throw DomainException.validation(
                    "CRM ticket cannot transition from " + current + " to " + target
            );
        }
    }
}
