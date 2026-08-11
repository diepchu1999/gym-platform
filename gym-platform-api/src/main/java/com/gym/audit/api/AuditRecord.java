package com.gym.audit.api;

import com.gym.staff.api.StaffPrincipalRef;

public record AuditRecord(
        AuditActor actor,
        String action,
        AuditEntity entity,
        Object beforeSnapshot,
        Object afterSnapshot
) {
    public AuditRecord {
        if (actor == null) {
            throw new IllegalArgumentException("audit actor is required");
        }
        if (entity == null) {
            throw new IllegalArgumentException("audit entity is required");
        }
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("audit action is required");
        }
        action = action.trim();
        if (action.length() > 60) {
            throw new IllegalArgumentException("audit action must not exceed 60 characters");
        }
    }

    public static AuditRecord staffAction(
            StaffPrincipalRef actor,
            String action,
            String entityType,
            long entityId,
            String entityCode,
            long branchId,
            Object beforeSnapshot,
            Object afterSnapshot
    ) {
        if (actor == null) {
            throw new IllegalArgumentException("staff audit actor is required");
        }
        return new AuditRecord(
                AuditActor.staff(actor.id(), actor.employeeCode()),
                action,
                AuditEntity.branchScoped(entityType, entityId, entityCode, branchId),
                beforeSnapshot,
                afterSnapshot
        );
    }

    public static AuditRecord staffAction(
            long actorId,
            String actorEmployeeCode,
            String action,
            String entityType,
            long entityId,
            String entityCode,
            long branchId,
            Object beforeSnapshot,
            Object afterSnapshot
    ) {
        return new AuditRecord(
                AuditActor.staff(actorId, actorEmployeeCode),
                action,
                AuditEntity.branchScoped(entityType, entityId, entityCode, branchId),
                beforeSnapshot,
                afterSnapshot
        );
    }
}
