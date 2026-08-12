package com.gym.selfservice.adapter.in.rest.member;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.gym.checkin.api.MemberCheckinDirectory;
import com.gym.checkin.api.MemberCheckinRef;
import com.gym.groupclass.api.MemberClassPassEntitlementRef;
import com.gym.massage.api.MemberMassageEntitlementRef;
import com.gym.member.application.port.in.GetOwnMemberProfileUseCase;
import com.gym.member.application.view.OwnMemberProfile;
import com.gym.member.domain.MemberStatus;
import com.gym.membership.api.MemberMembershipDirectory;
import com.gym.membership.api.MemberMembershipRef;
import com.gym.privateroom.api.MemberPrivateRoomEntitlementRef;
import com.gym.pt.api.MemberPtPassEntitlementRef;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.security.api.MemberPrincipalService;
import com.gym.selfservice.application.port.in.GetMemberBookingsUseCase;
import com.gym.selfservice.application.port.in.GetMemberEntitlementsUseCase;
import com.gym.selfservice.application.view.MemberBookingView;
import com.gym.selfservice.application.view.MemberEntitlementsView;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
@AutoConfigureMockMvc
class MemberSelfServiceHttpIntegrationTests {
    private static final String MEMBER_TOKEN = "member-self-service-token";
    private static final String STAFF_TOKEN = "staff-self-service-token";
    private static final String MEMBER_SUB = "00000000-0000-0000-0000-000000000101";
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-12T10:00:00+07:00");
    private static final Set<String> FORBIDDEN_FIELDS = Set.of(
            "id", "memberId", "userAccountId", "keycloakUserId", "sub",
            "cccd", "maskedCccd", "frontImageKey", "backImageKey",
            "studentCardImageKey", "crmNotes", "careNotes", "internalTickets",
            "auditSnapshot", "costPrice", "providerTransaction", "providerTransactionId",
            "roles", "permissions", "employeeCode", "staffEmail", "staffPhone"
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private MemberPrincipalService principalService;

    @MockitoBean
    private GetOwnMemberProfileUseCase profileUseCase;

    @MockitoBean
    private MemberMembershipDirectory membershipDirectory;

    @MockitoBean
    private MemberCheckinDirectory checkinDirectory;

    @MockitoBean
    private GetMemberBookingsUseCase bookingsUseCase;

    @MockitoBean
    private GetMemberEntitlementsUseCase entitlementsUseCase;

    @BeforeEach
    void stubMemberData() {
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String token = invocation.getArgument(0, String.class);
            if (MEMBER_TOKEN.equals(token)) {
                return jwt(token, MEMBER_SUB, "MEMBER");
            }
            return jwt(token, "00000000-0000-0000-0000-000000000102", "STAFF");
        });
        when(principalService.resolveMemberPrincipal(MEMBER_SUB)).thenReturn(
                new MemberPrincipalRef(101L, "MEM-A", 11L, "ACTIVE")
        );
        when(profileUseCase.handle(MEMBER_SUB)).thenReturn(profile(MemberStatus.ACTIVE));
        when(membershipDirectory.findActiveForMember(101L)).thenReturn(Optional.of(
                new MemberMembershipRef(
                        "MSH-001", "PLAN-001", "Annual", "YEARLY", "ACTIVE", NOW, NOW.plusYears(1)
                )
        ));
        when(checkinDirectory.findHistory(101L, 0, 20)).thenReturn(PageResponse.ofPageIndex(
                List.of(new MemberCheckinRef(
                        "BR-001", "District 1", "ENTRY", NOW, NOW.toLocalDate(), "ALLOWED", null
                )),
                1,
                0,
                20
        ));
        MemberBookingView booking = new MemberBookingView(
                "BKG-A", "PT", "BR-001", "District 1", NOW, NOW.plusMinutes(90),
                "CONFIRMED", "PAID",
                new MemberBookingView.ServiceView("PTR-001", "Standard", "PTT-001", null, 90, null)
        );
        when(bookingsUseCase.findPage(MEMBER_SUB, 0, 20))
                .thenReturn(PageResponse.ofPageIndex(List.of(booking), 1, 0, 20));
        when(bookingsUseCase.findDetail(MEMBER_SUB, "BKG-A")).thenReturn(booking);
        when(bookingsUseCase.findDetail(MEMBER_SUB, "BKG-B"))
                .thenThrow(DomainException.notFound("Booking not found: BKG-B"));
        when(entitlementsUseCase.handle(MEMBER_SUB)).thenReturn(new MemberEntitlementsView(
                List.of(new MemberClassPassEntitlementRef(
                        "GCP-001", "GCT-001", "Yoga", 10, 8, NOW, NOW.plusMonths(2), "ACTIVE"
                )),
                List.of(new MemberPtPassEntitlementRef(
                        "PTP-001", "PTT-001", "Standard", 10, 6, NOW, NOW.plusMonths(2), "ACTIVE"
                )),
                new MemberPrivateRoomEntitlementRef(true, LocalDate.of(2026, 8, 1), 120, 30, 0, 90),
                new MemberMassageEntitlementRef(true, LocalDate.of(2026, 8, 10), 3, 1, 2)
        ));
    }

    @Test
    void requestMemberCodeCannotOverrideJwtOwnership() throws Exception {
        mockMvc.perform(get("/api/v1/me/profile")
                        .header("Authorization", bearer(MEMBER_TOKEN))
                        .queryParam("memberCode", "MEM-B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberCode\":\"MEM-B\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("MEM-A"));

        mockMvc.perform(get("/api/v1/me/members/MEM-B/profile")
                        .header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherMembersBookingLooksAbsent() throws Exception {
        mockMvc.perform(get("/api/v1/me/bookings/BKG-B")
                        .header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @EnumSource(value = MemberStatus.class, names = {"INACTIVE", "SUSPENDED", "BLACKLISTED"})
    void lockedMemberCanReadOneNeutralStatus(MemberStatus status) throws Exception {
        when(profileUseCase.handle(MEMBER_SUB)).thenReturn(profile(status));

        String body = mockMvc.perform(get("/api/v1/me/profile")
                        .header("Authorization", bearer(MEMBER_TOKEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCESS_RESTRICTED"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(body.contains("BLACKLISTED"));
    }

    @Test
    void staffTokenCannotReadMemberSelfService() throws Exception {
        mockMvc.perform(get("/api/v1/me/profile").header("Authorization", bearer(STAFF_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void allMemberResponsesExcludeForbiddenContractFields() throws Exception {
        List<String> paths = List.of(
                "/api/v1/me/profile",
                "/api/v1/me/membership",
                "/api/v1/me/checkins",
                "/api/v1/me/bookings",
                "/api/v1/me/bookings/BKG-A",
                "/api/v1/me/entitlements"
        );

        for (String path : paths) {
            MvcResult result = mockMvc.perform(get(path).header("Authorization", bearer(MEMBER_TOKEN)))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
            Set<String> actualFields = new HashSet<>();
            collectFieldNames(json, actualFields);
            assertTrue(
                    actualFields.stream().noneMatch(FORBIDDEN_FIELDS::contains),
                    () -> path + " exposes forbidden fields: " + actualFields
            );
            assertFalse(result.getResponse().getContentAsString().contains("BLACKLISTED"));
        }
    }

    private static OwnMemberProfile profile(MemberStatus status) {
        return new OwnMemberProfile(
                "MEM-A", "Member A", "0901234567", "member.a@example.com", null, null,
                "BR-001", "District 1", false, status
        );
    }

    private static void collectFieldNames(JsonNode node, Set<String> fields) {
        if (node.isObject()) {
            node.properties().forEach(entry -> {
                fields.add(entry.getKey());
                collectFieldNames(entry.getValue(), fields);
            });
        } else if (node.isArray()) {
            node.forEach(child -> collectFieldNames(child, fields));
        }
    }

    private static Jwt jwt(String token, String subject, String role) {
        return Jwt.withTokenValue(token)
                .header("alg", "RS256")
                .subject(subject)
                .claim("preferred_username", subject)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
