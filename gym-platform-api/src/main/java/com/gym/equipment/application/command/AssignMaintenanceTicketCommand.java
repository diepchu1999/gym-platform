package com.gym.equipment.application.command;

import com.gym.shared.validation.Validations;

public record AssignMaintenanceTicketCommand(
        String ticketCode,
        String assigneeEmployeeCode,
        String note,
        String keycloakUserId
) {
    public static AssignMaintenanceTicketCommand from(
            String ticketCode,
            String assigneeEmployeeCode,
            String note,
            String keycloakUserId
    ) {
        return new AssignMaintenanceTicketCommand(
                EquipmentCommandValidation.requiredText(ticketCode, "ticketCode", 30),
                EquipmentCommandValidation.requiredText(
                        assigneeEmployeeCode,
                        "assigneeEmployeeCode",
                        40
                ),
                EquipmentCommandValidation.optionalText(note, "note", 2_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
