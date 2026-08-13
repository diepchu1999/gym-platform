package com.gym.security.adapter.in.rest;

import com.gym.security.application.port.in.GetCurrentStaffAccessUseCase;
import com.gym.security.application.view.StaffAccessProfile;
import com.gym.security.application.view.StaffAccessScope;
import com.gym.security.application.view.StaffBranchAccess;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MeControllerTests {
    private static final String SUBJECT = "00000000-0000-0000-0000-000000000001";

    @Test
    void returnsTheAdminAccessContractUsedByTheSpa() {
        GetCurrentStaffAccessUseCase useCase = mock(GetCurrentStaffAccessUseCase.class);
        when(useCase.handle(SUBJECT)).thenReturn(new StaffAccessProfile(
                "STF-001",
                "Le Tan",
                StaffAccessScope.BRANCH_SCOPED,
                List.of(),
                List.of(new StaffBranchAccess(
                        "BR-001",
                        "Quan 1",
                        true,
                        List.of("CHECKIN_SUPPORT", "MEMBER_CREATE")
                ))
        ));
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(SUBJECT)
                .claim("preferred_username", "reception.one")
                .claim("realm_access", Map.of("roles", List.of("STAFF")))
                .issuedAt(Instant.parse("2026-08-13T00:00:00Z"))
                .expiresAt(Instant.parse("2026-08-13T01:00:00Z"))
                .build();
        TestingAuthenticationToken authentication = new TestingAuthenticationToken(
                "reception.one",
                null,
                "ROLE_STAFF"
        );

        var response = new MeController(useCase).me(jwt, authentication);
        JsonNode data = new ObjectMapper().valueToTree(response.data());

        assertEquals("STF-001", data.get("staff").get("employeeCode").asText());
        assertEquals("BRANCH_SCOPED", data.get("accessScope").asText());
        assertEquals("BR-001", data.get("branches").get(0).get("code").asText());
        assertEquals(
                List.of("CHECKIN_SUPPORT", "MEMBER_CREATE"),
                new ObjectMapper().convertValue(
                        data.get("branches").get(0).get("effectivePermissions"),
                        new tools.jackson.core.type.TypeReference<List<String>>() { }
                )
        );
    }
}
