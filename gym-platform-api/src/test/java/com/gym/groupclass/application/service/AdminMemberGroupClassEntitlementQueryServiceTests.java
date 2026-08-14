package com.gym.groupclass.application.service;

import com.gym.groupclass.api.MemberClassPassEntitlementDirectory;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.query.GetMemberGroupClassEntitlementsQuery;
import com.gym.kyc.api.KycDirectory;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminMemberGroupClassEntitlementQueryServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-14T10:00:00Z");
    private static final MemberRef MEMBER = new MemberRef(
            11L,
            "MEM-000001",
            "Nguyen Van A",
            "0900000000",
            2L,
            MemberStatus.ACTIVE
    );
    private BranchAuthorizationService authorizationService;
    private MemberDirectory memberDirectory;
    private MemberClassPassEntitlementDirectory entitlementDirectory;
    private KycDirectory kycDirectory;
    private ReadGroupClassPort readPort;
    private AdminMemberGroupClassEntitlementQueryService service;

    @BeforeEach
    void setUp() {
        authorizationService = mock(BranchAuthorizationService.class);
        memberDirectory = mock(MemberDirectory.class);
        entitlementDirectory = mock(MemberClassPassEntitlementDirectory.class);
        kycDirectory = mock(KycDirectory.class);
        readPort = mock(ReadGroupClassPort.class);
        service = new AdminMemberGroupClassEntitlementQueryService(
                authorizationService,
                memberDirectory,
                entitlementDirectory,
                kycDirectory,
                readPort,
                Clock.fixed(Instant.parse("2026-08-14T10:00:00Z"), ZoneOffset.UTC)
        );
        when(memberDirectory.findRefByCode(MEMBER.code())).thenReturn(Optional.of(MEMBER));
        when(entitlementDirectory.findActive(MEMBER.id(), NOW)).thenReturn(List.of());
    }

    @Test
    void authorizesTheStaffBranchBeforeResolvingTheTargetMember() {
        when(kycDirectory.isTrialActive(MEMBER.id(), NOW)).thenReturn(false);

        service.handle(query());

        var order = inOrder(authorizationService, memberDirectory);
        order.verify(authorizationService).requireBranchPermission(
                "subject",
                "HCM-Q1",
                SecurityPermission.BOOKING_MANAGE
        );
        order.verify(memberDirectory).findRefByCode(MEMBER.code());
    }

    @Test
    void reportsAnAvailableTrialWhenNoTrialBookingHasConsumedIt() {
        when(kycDirectory.isTrialActive(MEMBER.id(), NOW)).thenReturn(true);
        when(readPort.existsUnrestoredTrialEntitlement(MEMBER.id())).thenReturn(false);

        var result = service.handle(query());

        assertEquals("AVAILABLE", result.trial().status());
        assertEquals(1, result.trial().remainingSessions());
    }

    @Test
    void reportsAUsedTrialWhenAnUnrestoredTrialBookingExists() {
        when(kycDirectory.isTrialActive(MEMBER.id(), NOW)).thenReturn(true);
        when(readPort.existsUnrestoredTrialEntitlement(MEMBER.id())).thenReturn(true);

        var result = service.handle(query());

        assertEquals("USED", result.trial().status());
        assertEquals(0, result.trial().remainingSessions());
    }

    private static GetMemberGroupClassEntitlementsQuery query() {
        return GetMemberGroupClassEntitlementsQuery.from(
                MEMBER.code(),
                "HCM-Q1",
                "subject"
        );
    }
}
