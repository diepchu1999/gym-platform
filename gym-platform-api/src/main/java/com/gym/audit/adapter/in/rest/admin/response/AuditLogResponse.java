package com.gym.audit.adapter.in.rest.admin.response;

import com.gym.audit.application.view.AuditLogListItem;
import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record AuditLogResponse(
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
    public static AuditLogResponse fromDomain(AuditLogListItem source) {
        return new AuditLogResponse(
                source.actorType(),
                source.actorCode(),
                source.action(),
                source.entityType(),
                source.entityCode(),
                source.branchCode(),
                source.beforeSnapshot(),
                source.afterSnapshot(),
                source.ipAddress(),
                source.createdAt()
        );
    }
}
