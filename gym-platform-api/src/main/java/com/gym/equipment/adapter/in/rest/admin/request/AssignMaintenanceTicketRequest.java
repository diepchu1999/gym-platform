package com.gym.equipment.adapter.in.rest.admin.request;

public record AssignMaintenanceTicketRequest(
        String assigneeEmployeeCode,
        String note
) {
}
