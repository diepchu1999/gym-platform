package com.gym.member.application.service;

import com.gym.identity.api.MemberAccountProvisioning;
import com.gym.identity.api.UserAccountRef;
import com.gym.member.application.view.MemberAccountProvisioningResult;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberAccountCommandServiceTests {
    private static final UUID KEYCLOAK_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000061");
    private static final String ACTOR_SUB = "00000000-0000-0000-0000-000000000071";

    private final MemberAccountAccessService access = mock(MemberAccountAccessService.class);
    private final MemberAccountLinkTransaction link = mock(MemberAccountLinkTransaction.class);
    private final MemberAccountProvisioning provisioning = mock(MemberAccountProvisioning.class);
    private final MemberAccountCommandService service = new MemberAccountCommandService(access, link, provisioning);

    @Test
    void authorizesBeforeCallingKeycloakAndLinksBeforeRequestingEmail() {
        var target = new MemberAccountAccessService.ProvisioningTarget(
                "MEM-000061",
                "0901234567",
                "member@example.com"
        );
        UserAccountRef account = account();
        when(access.authorize("MEM-000061", ACTOR_SUB)).thenReturn(target);
        when(provisioning.ensureMemberAccount("MEM-000061", "0901234567", "member@example.com"))
                .thenReturn(account);
        when(link.link("MEM-000061", ACTOR_SUB, account))
                .thenReturn(new MemberAccountLinkTransaction.LinkResult("MEM-000061", KEYCLOAK_USER_ID, true));

        MemberAccountProvisioningResult result = service.handle("MEM-000061", ACTOR_SUB);

        assertEquals(MemberAccountProvisioningResult.Outcome.PROVISIONED, result.outcome());
        assertEquals(MemberAccountProvisioningResult.SetupEmailStatus.REQUESTED, result.setupEmailStatus());
        InOrder sequence = inOrder(access, provisioning, link);
        sequence.verify(access).authorize("MEM-000061", ACTOR_SUB);
        sequence.verify(provisioning).ensureMemberAccount("MEM-000061", "0901234567", "member@example.com");
        sequence.verify(link).link("MEM-000061", ACTOR_SUB, account);
        sequence.verify(provisioning).requestInitialCredentialSetup(KEYCLOAK_USER_ID);
    }

    @Test
    void authorizationFailurePreventsAnyKeycloakCall() {
        when(access.authorize("MEM-000061", ACTOR_SUB))
                .thenThrow(DomainException.forbidden("Missing permission"));

        assertThrows(DomainException.class, () -> service.handle("MEM-000061", ACTOR_SUB));

        verify(provisioning, never()).ensureMemberAccount(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
        verify(link, never()).link(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void emailFailureReturnsLinkedButRetryRequiredInsteadOfThrowing() {
        var target = new MemberAccountAccessService.ProvisioningTarget(
                "MEM-000061",
                "0901234567",
                "member@example.com"
        );
        UserAccountRef account = account();
        when(access.authorize("MEM-000061", ACTOR_SUB)).thenReturn(target);
        when(provisioning.ensureMemberAccount("MEM-000061", "0901234567", "member@example.com"))
                .thenReturn(account);
        when(link.link("MEM-000061", ACTOR_SUB, account))
                .thenReturn(new MemberAccountLinkTransaction.LinkResult("MEM-000061", KEYCLOAK_USER_ID, false));
        org.mockito.Mockito.doThrow(new IllegalStateException("SMTP is unavailable"))
                .when(provisioning)
                .requestInitialCredentialSetup(KEYCLOAK_USER_ID);

        MemberAccountProvisioningResult result = service.handle("MEM-000061", ACTOR_SUB);

        assertEquals(MemberAccountProvisioningResult.Outcome.REINVITED, result.outcome());
        assertEquals(MemberAccountProvisioningResult.SetupEmailStatus.RETRY_REQUIRED, result.setupEmailStatus());
    }

    private static UserAccountRef account() {
        return new UserAccountRef(
                61L,
                KEYCLOAK_USER_ID,
                "MEMBER",
                "0901234567",
                "member@example.com",
                "ACTIVE"
        );
    }
}
