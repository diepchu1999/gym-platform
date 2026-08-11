package com.gym.audit.api;

public record AuditEntity(
        String type,
        Long id,
        String code,
        Long branchId
) {
    public AuditEntity {
        type = requireText(type, "audit entity type", 60);
        code = requireText(code, "audit entity code", 80);
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("audit entity id must be positive");
        }
        if (branchId != null && branchId <= 0) {
            throw new IllegalArgumentException("audit branch id must be positive");
        }
    }

    public static AuditEntity branchScoped(String type, long id, String code, long branchId) {
        return new AuditEntity(type, id, code, branchId);
    }

    public static AuditEntity global(String type, long id, String code) {
        return new AuditEntity(type, id, code, null);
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
