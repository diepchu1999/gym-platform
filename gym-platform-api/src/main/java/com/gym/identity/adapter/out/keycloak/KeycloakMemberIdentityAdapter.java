package com.gym.identity.adapter.out.keycloak;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gym.identity.application.port.out.MemberIdentityProviderPort;
import com.gym.shared.error.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
class KeycloakMemberIdentityAdapter implements MemberIdentityProviderPort {
    private static final String MEMBER_ROLE = "MEMBER";
    private static final String STAFF_ROLE = "STAFF";
    private static final String MEMBER_CODE_ATTRIBUTE = "memberCode";

    private final RestClient restClient;
    private final String realm;
    private final String clientId;
    private final String clientSecret;
    private final String memberWebClientId;
    private final String setupRedirectUri;
    private final long setupActionLifespanSeconds;

    KeycloakMemberIdentityAdapter(
            @Value("${keycloak.admin.base-url}") String baseUrl,
            @Value("${keycloak.admin.realm}") String realm,
            @Value("${keycloak.admin.client-id}") String clientId,
            @Value("${keycloak.admin.client-secret:}") String clientSecret,
            @Value("${keycloak.member.client-id}") String memberWebClientId,
            @Value("${keycloak.member.setup-redirect-uri}") String setupRedirectUri,
            @Value("${keycloak.member.setup-action-lifespan}") Duration setupActionLifespan
    ) {
        this.restClient = RestClient.create(stripTrailingSlash(baseUrl));
        this.realm = requireConfigured(realm, "keycloak.admin.realm");
        this.clientId = requireConfigured(clientId, "keycloak.admin.client-id");
        this.clientSecret = clientSecret == null ? "" : clientSecret.trim();
        this.memberWebClientId = requireConfigured(memberWebClientId, "keycloak.member.client-id");
        this.setupRedirectUri = requireConfigured(setupRedirectUri, "keycloak.member.setup-redirect-uri");
        if (setupActionLifespan == null || setupActionLifespan.isZero() || setupActionLifespan.isNegative()) {
            throw new IllegalStateException("keycloak.member.setup-action-lifespan must be positive");
        }
        this.setupActionLifespanSeconds = setupActionLifespan.toSeconds();
    }

    @Override
    public UUID ensureMemberUser(String memberCode, String normalizedPhone, String email) {
        String token = accessToken();
        KeycloakUser user = findByUsername(token, normalizedPhone);
        if (user == null) {
            user = createOrReload(token, memberCode, normalizedPhone, email);
        }
        requireOwnedMemberUser(user, memberCode, normalizedPhone, email);
        ensureExclusiveMemberRole(token, user.id());
        return parseUserId(user.id());
    }

    @Override
    public void requestInitialCredentialSetup(UUID keycloakUserId) {
        String token = accessToken();
        try {
            restClient.put()
                    .uri(uriBuilder -> uriBuilder
                            .path("/admin/realms/{realm}/users/{userId}/execute-actions-email")
                            .queryParam("client_id", memberWebClientId)
                            .queryParam("redirect_uri", setupRedirectUri)
                            .queryParam("lifespan", setupActionLifespanSeconds)
                            .build(realm, keycloakUserId))
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of("VERIFY_EMAIL", "UPDATE_PASSWORD"))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            throw keycloakFailure("Keycloak could not send the member setup email", exception);
        }
    }

    private KeycloakUser createOrReload(
            String token,
            String memberCode,
            String normalizedPhone,
            String email
    ) {
        URI location;
        try {
            location = restClient.post()
                    .uri("/admin/realms/{realm}/users", realm)
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new CreateUserRequest(
                            normalizedPhone,
                            email,
                            true,
                            false,
                            Map.of(MEMBER_CODE_ATTRIBUTE, List.of(memberCode))
                    ))
                    .retrieve()
                    .toBodilessEntity()
                    .getHeaders()
                    .getLocation();
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 409) {
                KeycloakUser concurrent = findByUsername(token, normalizedPhone);
                if (concurrent != null) {
                    return concurrent;
                }
                throw DomainException.conflict(
                        "Member phone or email is already used by another Keycloak account"
                );
            }
            throw keycloakFailure("Keycloak could not create the member user", exception);
        }
        if (location == null) {
            throw new IllegalStateException("Keycloak user creation did not return a Location header");
        }

        KeycloakUser created = findByUsername(token, normalizedPhone);
        if (created == null || !location.toString().endsWith("/" + created.id())) {
            throw new IllegalStateException("Created Keycloak member user could not be reloaded");
        }
        return created;
    }

    private KeycloakUser findByUsername(String token, String username) {
        try {
            KeycloakUser[] users = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/admin/realms/{realm}/users")
                            .queryParam("username", username)
                            .queryParam("exact", true)
                            .build(realm))
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .retrieve()
                    .body(KeycloakUser[].class);
            if (users == null || users.length == 0) {
                return null;
            }
            if (users.length != 1) {
                throw new IllegalStateException("Keycloak returned multiple users for one exact username");
            }
            return users[0];
        } catch (RestClientResponseException exception) {
            throw keycloakFailure("Keycloak could not query the member user", exception);
        }
    }

    private void ensureExclusiveMemberRole(String token, String userId) {
        List<RoleRepresentation> roles = effectiveRealmRoles(token, userId);
        if (roles.stream().anyMatch(role -> STAFF_ROLE.equals(role.name()))) {
            throw DomainException.conflict("Keycloak user already has the STAFF role");
        }
        if (roles.stream().anyMatch(role -> MEMBER_ROLE.equals(role.name()))) {
            return;
        }

        RoleRepresentation memberRole = availableRealmRoles(token, userId).stream()
                .filter(role -> MEMBER_ROLE.equals(role.name()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Required Keycloak realm role is unavailable for member assignment: " + MEMBER_ROLE
                ));
        try {
            restClient.post()
                    .uri("/admin/realms/{realm}/users/{userId}/role-mappings/realm", realm, userId)
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(memberRole))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            throw keycloakFailure("Keycloak could not assign the MEMBER role", exception);
        }
    }

    private List<RoleRepresentation> effectiveRealmRoles(String token, String userId) {
        try {
            RoleRepresentation[] roles = restClient.get()
                    .uri(
                            "/admin/realms/{realm}/users/{userId}/role-mappings/realm/composite",
                            realm,
                            userId
                    )
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .retrieve()
                    .body(RoleRepresentation[].class);
            return roles == null ? List.of() : Arrays.asList(roles);
        } catch (RestClientResponseException exception) {
            throw keycloakFailure("Keycloak could not read effective member realm roles", exception);
        }
    }

    private List<RoleRepresentation> availableRealmRoles(String token, String userId) {
        try {
            RoleRepresentation[] roles = restClient.get()
                    .uri(
                            "/admin/realms/{realm}/users/{userId}/role-mappings/realm/available",
                            realm,
                            userId
                    )
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .retrieve()
                    .body(RoleRepresentation[].class);
            return roles == null ? List.of() : Arrays.asList(roles);
        } catch (RestClientResponseException exception) {
            throw keycloakFailure("Keycloak could not read assignable member roles", exception);
        }
    }

    private String accessToken() {
        requireProvisioningSecret();
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        try {
            TokenResponse response = restClient.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
            if (response == null || response.accessToken() == null || response.accessToken().isBlank()) {
                throw new IllegalStateException("Keycloak client credentials response did not contain an access token");
            }
            return response.accessToken();
        } catch (RestClientResponseException exception) {
            throw keycloakFailure("Keycloak provisioning client authentication failed", exception);
        }
    }

    private void requireProvisioningSecret() {
        if (clientSecret.isBlank()) {
            throw new IllegalStateException(
                    "KEYCLOAK_PROVISIONING_CLIENT_SECRET is required for member account provisioning"
            );
        }
    }

    private static void requireOwnedMemberUser(
            KeycloakUser user,
            String memberCode,
            String normalizedPhone,
            String email
    ) {
        String linkedMemberCode = firstAttribute(user.attributes(), MEMBER_CODE_ATTRIBUTE);
        if (!normalizedPhone.equals(user.username())
                || user.email() == null
                || !email.equalsIgnoreCase(user.email())
                || !memberCode.equals(linkedMemberCode)) {
            throw DomainException.conflict(
                    "Existing Keycloak user does not belong to this member or has different login identifiers"
            );
        }
        if (!Boolean.TRUE.equals(user.enabled())) {
            throw DomainException.conflict("Existing Keycloak member user is disabled");
        }
    }

    private static String firstAttribute(Map<String, List<String>> attributes, String name) {
        if (attributes == null) {
            return null;
        }
        List<String> values = attributes.get(name);
        return values == null || values.isEmpty() ? null : values.getFirst();
    }

    private static UUID parseUserId(String userId) {
        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Keycloak returned an invalid user id", exception);
        }
    }

    private static String stripTrailingSlash(String value) {
        String configured = requireConfigured(value, "keycloak.admin.base-url");
        return configured.endsWith("/") ? configured.substring(0, configured.length() - 1) : configured;
    }

    private static String requireConfigured(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(property + " is required");
        }
        return value.trim();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static IllegalStateException keycloakFailure(
            String message,
            RestClientResponseException exception
    ) {
        return new IllegalStateException(message + " (status=" + exception.getStatusCode().value() + ")", exception);
    }

    private record TokenResponse(@JsonProperty("access_token") String accessToken) {
    }

    private record CreateUserRequest(
            String username,
            String email,
            boolean enabled,
            boolean emailVerified,
            Map<String, List<String>> attributes
    ) {
    }

    private record KeycloakUser(
            String id,
            String username,
            String email,
            Boolean enabled,
            Map<String, List<String>> attributes
    ) {
    }

    private record RoleRepresentation(
            String id,
            String name,
            String description,
            Boolean composite,
            Boolean clientRole,
            String containerId
    ) {
    }
}
