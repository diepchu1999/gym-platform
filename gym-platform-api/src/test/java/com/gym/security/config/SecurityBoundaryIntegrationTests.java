package com.gym.security.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
@AutoConfigureMockMvc
@Import(SecurityBoundaryIntegrationTests.SecurityProbeController.class)
class SecurityBoundaryIntegrationTests {
    private static final String STAFF_TOKEN = "staff-token";
    private static final String MEMBER_TOKEN = "member-token";
    private static final String DUAL_ROLE_TOKEN = "dual-role-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void stubTokens() {
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> switch (invocation.getArgument(0, String.class)) {
            case STAFF_TOKEN -> jwt(STAFF_TOKEN, "00000000-0000-0000-0000-000000000001", "STAFF");
            case MEMBER_TOKEN -> jwt(MEMBER_TOKEN, "00000000-0000-0000-0000-000000000002", "MEMBER");
            case DUAL_ROLE_TOKEN -> jwt(
                    DUAL_ROLE_TOKEN,
                    "00000000-0000-0000-0000-000000000003",
                    "STAFF",
                    "MEMBER"
            );
            default -> throw new IllegalArgumentException("Unknown test token");
        });
    }

    @Test
    void memberTokenMustNotReachAdminOrStaffCheckinNamespaces() throws Exception {
        mockMvc.perform(get("/api/v1/admin/security-boundary-probe").header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/checkins/security-boundary-probe").header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffTokenMustReachStaffNamespacesButNotMemberNamespaces() throws Exception {
        mockMvc.perform(get("/api/v1/admin/security-boundary-probe").header("Authorization", bearer(STAFF_TOKEN)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/checkins/security-boundary-probe").header("Authorization", bearer(STAFF_TOKEN)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/me/security-boundary-probe").header("Authorization", bearer(STAFF_TOKEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/client/security-boundary-probe").header("Authorization", bearer(STAFF_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void memberTokenMustReachOnlyMemberAndClientNamespaces() throws Exception {
        mockMvc.perform(get("/api/v1/me/security-boundary-probe").header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/client/security-boundary-probe").header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isOk());
    }

    @Test
    void dualRoleTokenMustBeDeniedFromBothSides() throws Exception {
        mockMvc.perform(get("/api/v1/admin/security-boundary-probe").header("Authorization", bearer(DUAL_ROLE_TOKEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/checkins/security-boundary-probe").header("Authorization", bearer(DUAL_ROLE_TOKEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/me/security-boundary-probe").header("Authorization", bearer(DUAL_ROLE_TOKEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/client/security-boundary-probe").header("Authorization", bearer(DUAL_ROLE_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unmatchedAuthenticatedEndpointMustFailClosed() throws Exception {
        mockMvc.perform(get("/api/v1/unmatched/security-boundary-probe").header("Authorization", bearer(STAFF_TOKEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/unmatched/security-boundary-probe").header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyExactPublicGroupsRemainAnonymous() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());

        int callbackStatus = mockMvc.perform(post("/api/v1/payments/callback/security-probe"))
                .andReturn()
                .getResponse()
                .getStatus();
        if (callbackStatus == 401 || callbackStatus == 403) {
            throw new AssertionError("Payment callback POST must pass the HTTP security boundary");
        }

        mockMvc.perform(get("/api/v1/payments/callback/security-probe"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void everyProductionApiEndpointMustBelongToAnExplicitSecurityNamespace() {
        List<String> unexpected = handlerMapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().getBeanType() != SecurityProbeController.class)
                .flatMap(entry -> entry.getKey().getPatternValues().stream())
                .filter(path -> path.startsWith("/api/"))
                .filter(path -> !isKnownSecurityNamespace(path))
                .sorted()
                .toList();

        if (!unexpected.isEmpty()) {
            throw new AssertionError("API endpoints missing an explicit security namespace: " + unexpected);
        }
    }

    private static Jwt jwt(String token, String subject, String... roles) {
        return Jwt.withTokenValue(token)
                .header("alg", "RS256")
                .subject(subject)
                .claim("preferred_username", subject)
                .claim("realm_access", Map.of("roles", List.of(roles)))
                .build();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static boolean isKnownSecurityNamespace(String path) {
        return path.startsWith("/api/v1/admin/")
                || path.startsWith("/api/v1/checkins/")
                || path.startsWith("/api/v1/me/")
                || path.startsWith("/api/v1/client/")
                || path.startsWith("/api/v1/payments/callback/");
    }

    @RestController
    static class SecurityProbeController {
        @GetMapping({
                "/api/v1/admin/security-boundary-probe",
                "/api/v1/checkins/security-boundary-probe",
                "/api/v1/me/security-boundary-probe",
                "/api/v1/client/security-boundary-probe",
                "/api/v1/unmatched/security-boundary-probe"
        })
        String probe() {
            return "ok";
        }
    }
}
