package com.gym.audit.application.service;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuditSnapshotPolicyTests {
    private final AuditSnapshotPolicy policy = new AuditSnapshotPolicy(new ObjectMapper());

    @Test
    void safeTypedSnapshotIsAllowed() {
        assertDoesNotThrow(() -> policy.requireSafe(new SafeSnapshot(
                "APPROVED",
                "STF-000001",
                List.of("PACKAGE_SELL", "AUDIT_VIEW")
        )));
    }

    @Test
    void sensitiveFieldIsRejectedAtAnyDepth() {
        assertThrows(
                DomainException.class,
                () -> policy.requireSafe(new UnsafeEnvelope(
                        new UnsafeSnapshot("must-not-be-written")
                ))
        );
    }

    @Test
    void rawJsonAndGenericMapAreRejected() {
        assertThrows(DomainException.class, () -> policy.requireSafe("{\"status\":\"DONE\"}"));
        assertThrows(DomainException.class, () -> policy.requireSafe(Map.of("status", "DONE")));
    }

    private record SafeSnapshot(String status, String actorCode, List<String> permissions) {
    }

    private record UnsafeEnvelope(UnsafeSnapshot nested) {
    }

    private record UnsafeSnapshot(String identityHash) {
    }
}
