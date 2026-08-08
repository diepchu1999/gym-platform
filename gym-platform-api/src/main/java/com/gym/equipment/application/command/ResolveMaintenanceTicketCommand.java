package com.gym.equipment.application.command;

import com.gym.equipment.domain.EquipmentStatus;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record ResolveMaintenanceTicketCommand(
        String ticketCode,
        String resolution,
        BigDecimal cost,
        EquipmentStatus resolvedEquipmentStatus,
        String note,
        String keycloakUserId
) {
    public static ResolveMaintenanceTicketCommand from(
            String ticketCode,
            String resolution,
            BigDecimal cost,
            String resolvedEquipmentStatus,
            String note,
            String keycloakUserId
    ) {
        return new ResolveMaintenanceTicketCommand(
                EquipmentCommandValidation.requiredText(ticketCode, "ticketCode", 30),
                EquipmentCommandValidation.requiredText(resolution, "resolution", 4_000),
                EquipmentCommandValidation.optionalCost(cost),
                Enums.requireStrict(
                        EquipmentStatus.class,
                        "resolvedEquipmentStatus",
                        resolvedEquipmentStatus
                ),
                EquipmentCommandValidation.optionalText(note, "note", 2_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
