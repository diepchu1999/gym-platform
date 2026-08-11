package com.gym.audit.api;

import java.util.Locale;

public record AuditActor(
        Type type,
        Long id,
        String code
) {
    public AuditActor {
        if (type == null) {
            throw new IllegalArgumentException("audit actor type is required");
        }
        code = requireText(code, "audit actor code", 60);
        if (type == Type.SYSTEM && id != null) {
            throw new IllegalArgumentException("SYSTEM audit actor must not have an id");
        }
        if (type != Type.SYSTEM && (id == null || id <= 0)) {
            throw new IllegalArgumentException(type + " audit actor requires a positive id");
        }
    }

    public static AuditActor staff(long id, String employeeCode) {
        return new AuditActor(Type.STAFF, id, employeeCode);
    }

    public static AuditActor member(long id, String memberCode) {
        return new AuditActor(Type.MEMBER, id, memberCode);
    }

    public static AuditActor system() {
        return new AuditActor(Type.SYSTEM, null, "SYSTEM");
    }

    public enum Type {
        STAFF,
        MEMBER,
        SYSTEM;

        public String databaseValue() {
            return name().toUpperCase(Locale.ROOT);
        }
    }

    private static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(field + " must not exceed " + maxLength + " characters");
        }
        return normalized;
    }
}
