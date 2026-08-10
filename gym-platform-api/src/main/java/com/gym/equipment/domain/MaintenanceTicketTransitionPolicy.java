package com.gym.equipment.domain;

import com.gym.shared.error.DomainException;

public final class MaintenanceTicketTransitionPolicy {
    private MaintenanceTicketTransitionPolicy() {
    }

    public static void requireTransition(
            MaintenanceTicketStatus current,
            MaintenanceTicketStatus target
    ) {
        boolean allowed = switch (current) {
            case NEW -> target == MaintenanceTicketStatus.ASSIGNED;
            case ASSIGNED -> target == MaintenanceTicketStatus.IN_PROGRESS;
            case IN_PROGRESS -> target == MaintenanceTicketStatus.WAITING_CUSTOMER;
            case WAITING_CUSTOMER -> target == MaintenanceTicketStatus.RESOLVED;
            case RESOLVED -> target == MaintenanceTicketStatus.CLOSED;
            case CLOSED -> false;
        };
        if (!allowed) {
            throw DomainException.validation(
                    "Maintenance ticket cannot transition from "
                            + current + " to " + target
            );
        }
    }
}
