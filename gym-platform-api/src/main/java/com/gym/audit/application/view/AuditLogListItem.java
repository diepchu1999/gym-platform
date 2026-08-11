package com.gym.audit.application.view;

import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record AuditLogListItem(
        String actorType,
        String actorCode,
        String action,
        String entityType,
        String entityCode,
        String branchCode,
        JsonNode beforeSnapshot,
        JsonNode afterSnapshot,
        String ipAddress,
        OffsetDateTime createdAt
) {
}
