package com.gym.security.config;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeycloakMemberRealmContractTests {
    private static final Path REALM_EXPORT = Path.of(
            "..",
            "infra",
            "docker",
            "keycloak",
            "import",
            "gym-platform-realm.json"
    ).normalize();

    private final JsonNode realm = readRealm();

    @Test
    void memberWebUsesAuthorizationCodeWithPkceAndNoPasswordGrant() {
        JsonNode memberClient = client("gym-member-web");

        assertTrue(memberClient.get("publicClient").asBoolean());
        assertTrue(memberClient.get("standardFlowEnabled").asBoolean());
        assertFalse(memberClient.get("directAccessGrantsEnabled").asBoolean());
        assertEquals(
                "S256",
                memberClient.get("attributes").get("pkce.code.challenge.method").asText()
        );
    }

    @Test
    void adminWebUsesAuthorizationCodeWithPkceAndNoPasswordGrant() {
        JsonNode adminClient = client("gym-admin-web");

        assertTrue(adminClient.get("publicClient").asBoolean());
        assertTrue(adminClient.get("standardFlowEnabled").asBoolean());
        assertFalse(adminClient.get("directAccessGrantsEnabled").asBoolean());
        assertEquals(
                "S256",
                adminClient.get("attributes").get("pkce.code.challenge.method").asText()
        );
    }

    @Test
    void provisioningClientUsesInjectedSecretAndOnlyUserManagementRole() {
        JsonNode provisioningClient = client("gym-api-provisioning");
        JsonNode serviceAccount = StreamSupport.stream(realm.get("users").spliterator(), false)
                .filter(user -> "gym-api-provisioning".equals(user.path("serviceAccountClientId").asText()))
                .findFirst()
                .orElseThrow();

        assertTrue(provisioningClient.get("serviceAccountsEnabled").asBoolean());
        assertFalse(provisioningClient.get("publicClient").asBoolean());
        assertTrue(provisioningClient.get("fullScopeAllowed").asBoolean());
        assertEquals("${KEYCLOAK_PROVISIONING_CLIENT_SECRET}", provisioningClient.get("secret").asText());
        assertEquals(
                "manage-users",
                serviceAccount.get("clientRoles").get("realm-management").get(0).asText()
        );
        assertEquals(1, serviceAccount.get("clientRoles").get("realm-management").size());
    }

    @Test
    void realmDefinesMemberGateAndRetainsLoginEvents() {
        boolean memberRoleExists = StreamSupport.stream(
                        realm.get("roles").get("realm").spliterator(),
                        false
                )
                .anyMatch(role -> "MEMBER".equals(role.get("name").asText()));

        assertTrue(memberRoleExists);
        assertTrue(realm.get("loginWithEmailAllowed").asBoolean());
        assertTrue(realm.get("internationalizationEnabled").asBoolean());
        assertEquals(List.of("vi"), new ObjectMapper().convertValue(
                realm.get("supportedLocales"),
                new tools.jackson.core.type.TypeReference<List<String>>() { }
        ));
        assertEquals("vi", realm.get("defaultLocale").asText());
        assertTrue(realm.get("eventsEnabled").asBoolean());
        assertEquals(2_592_000L, realm.get("eventsExpiration").asLong());
    }

    private JsonNode client(String clientId) {
        JsonNode found = StreamSupport.stream(realm.get("clients").spliterator(), false)
                .filter(client -> clientId.equals(client.get("clientId").asText()))
                .findFirst()
                .orElse(null);
        assertNotNull(found, "Missing Keycloak client: " + clientId);
        return found;
    }

    private static JsonNode readRealm() {
        try {
            return new ObjectMapper().readTree(Files.readString(REALM_EXPORT));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read Keycloak realm export: " + REALM_EXPORT, exception);
        }
    }
}
