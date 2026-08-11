package com.gym.audit.application.service;

import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
class AuditSnapshotPolicy {
    private static final Set<String> FORBIDDEN_FIELDS = Set.of(
            "cccd",
            "identitynumber",
            "identityhash",
            "frontimagekey",
            "backimagekey",
            "studentcardimagekey",
            "documentkey",
            "accesstoken",
            "refreshtoken",
            "token",
            "secret",
            "password",
            "credential",
            "cardnumber",
            "paymentcard",
            "cvv",
            "cvc",
            "pan",
            "hash"
    );

    private final ObjectMapper objectMapper;

    AuditSnapshotPolicy(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    void requireSafe(Object snapshot) {
        if (snapshot == null) {
            return;
        }
        if (snapshot instanceof CharSequence || snapshot instanceof Map<?, ?>) {
            throw DomainException.validation(
                    "Audit snapshot must be a typed object, not raw JSON or a generic map"
            );
        }
        inspect(objectMapper.valueToTree(snapshot));
    }

    private static void inspect(JsonNode node) {
        if (node == null) {
            return;
        }
        if (node.isObject()) {
            for (var property : node.properties()) {
                String normalized = normalize(property.getKey());
                if (FORBIDDEN_FIELDS.contains(normalized)
                        || normalized.endsWith("token")
                        || normalized.endsWith("secret")
                        || normalized.endsWith("password")
                        || normalized.endsWith("hash")
                        || normalized.endsWith("imagekey")
                        || normalized.endsWith("documentkey")
                        || normalized.endsWith("objectkey")) {
                    throw DomainException.validation(
                            "Audit snapshot contains forbidden sensitive field: " + property.getKey()
                    );
                }
                inspect(property.getValue());
            }
            return;
        }
        if (node.isArray()) {
            node.values().forEach(AuditSnapshotPolicy::inspect);
        }
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
    }
}
