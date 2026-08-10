package com.gym.equipment.domain;

import com.gym.shared.error.DomainException;

public final class EquipmentStatusPolicy {
    private EquipmentStatusPolicy() {
    }

    public static void requireManualTransition(
            EquipmentStatus current,
            EquipmentStatus target
    ) {
        boolean allowed = switch (current) {
            case ACTIVE -> target == EquipmentStatus.NEED_MAINTENANCE
                    || target == EquipmentStatus.BROKEN
                    || target == EquipmentStatus.RETIRED;
            case NEED_MAINTENANCE -> target == EquipmentStatus.ACTIVE
                    || target == EquipmentStatus.BROKEN
                    || target == EquipmentStatus.RETIRED;
            case BROKEN -> target == EquipmentStatus.NEED_MAINTENANCE
                    || target == EquipmentStatus.RETIRED;
            case UNDER_MAINTENANCE, RETIRED -> false;
        };
        if (!allowed) {
            throw DomainException.validation(
                    "Equipment cannot be manually transitioned from "
                            + current + " to " + target
            );
        }
    }

    public static void requireCanReportIssue(EquipmentStatus status) {
        if (status == EquipmentStatus.UNDER_MAINTENANCE
                || status == EquipmentStatus.RETIRED) {
            throw DomainException.validation(
                    "Equipment in status " + status + " cannot receive a new issue report"
            );
        }
    }

    public static void requireCanStartMaintenance(EquipmentStatus status) {
        if (status != EquipmentStatus.BROKEN
                && status != EquipmentStatus.NEED_MAINTENANCE) {
            throw DomainException.conflict(
                    "Maintenance cannot start while equipment status is " + status
            );
        }
    }

    public static void requireResolutionStatus(EquipmentStatus status) {
        if (status != EquipmentStatus.ACTIVE && status != EquipmentStatus.RETIRED) {
            throw DomainException.validation(
                    "resolvedEquipmentStatus must be ACTIVE or RETIRED"
            );
        }
    }
}
