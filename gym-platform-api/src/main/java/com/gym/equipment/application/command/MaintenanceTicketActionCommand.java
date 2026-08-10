package com.gym.equipment.application.command;

import com.gym.shared.validation.Validations;

public record MaintenanceTicketActionCommand(
        String ticketCode,
        String note,
        String keycloakUserId
) {
    public static MaintenanceTicketActionCommand from(
            String ticketCode,
            String note,
            String keycloakUserId
    ) {
        return new MaintenanceTicketActionCommand(
                EquipmentCommandValidation.requiredText(ticketCode, "ticketCode", 30),
                EquipmentCommandValidation.optionalText(note, "note", 2_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
