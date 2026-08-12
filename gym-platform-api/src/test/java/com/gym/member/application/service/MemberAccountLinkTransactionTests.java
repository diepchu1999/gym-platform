package com.gym.member.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.UserAccountRef;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.application.port.out.WriteMemberPort;
import com.gym.member.domain.Member;
import com.gym.member.domain.MemberStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberAccountLinkTransactionTests {
    private static final String ACTOR_SUB = "00000000-0000-0000-0000-000000000071";
    private static final UUID KEYCLOAK_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000061");

    private final ReadMemberPort members = mock(ReadMemberPort.class);
    private final WriteMemberPort writer = mock(WriteMemberPort.class);
    private final BranchDirectory branches = mock(BranchDirectory.class);
    private final BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
    private final AuditRecorder audit = mock(AuditRecorder.class);
    private final MemberAccountLinkTransaction transaction = new MemberAccountLinkTransaction(
            members,
            writer,
            branches,
            authorization,
            audit
    );

    @Test
    void rechecksAuthorizationAndLinkConditionsInsideFinalTransaction() {
        UserAccountRef account = account("0901234567", "member@example.com");
        when(members.getByCode("MEM-000061")).thenReturn(Optional.of(member(null)));
        when(branches.findRefById(81L)).thenReturn(Optional.of(new BranchRef(81L, "HCM-01", "Central", true)));
        when(authorization.requireBranchPermission(
                ACTOR_SUB,
                "HCM-01",
                SecurityPermission.MEMBER_ACCOUNT_PROVISION
        )).thenReturn(new StaffPrincipalRef(71L, 72L, "STF-000071", "Receptionist"));
        when(members.findRefByUserAccountId(61L)).thenReturn(Optional.empty());
        when(writer.linkUserAccount(51L, 61L)).thenReturn(1);

        MemberAccountLinkTransaction.LinkResult result = transaction.link("MEM-000061", ACTOR_SUB, account);

        assertTrue(result.newlyLinked());
        verify(authorization).requireBranchPermission(
                ACTOR_SUB,
                "HCM-01",
                SecurityPermission.MEMBER_ACCOUNT_PROVISION
        );
        verify(writer).linkUserAccount(51L, 61L);
        verify(audit).record(any());
    }

    @Test
    void rejectsWhenLoginIdentifiersChangedWhileKeycloakWasBeingCalled() {
        UserAccountRef staleAccount = account("0901234567", "old@example.com");
        when(members.getByCode("MEM-000061")).thenReturn(Optional.of(member(null)));
        when(branches.findRefById(81L)).thenReturn(Optional.of(new BranchRef(81L, "HCM-01", "Central", true)));
        when(authorization.requireBranchPermission(
                ACTOR_SUB,
                "HCM-01",
                SecurityPermission.MEMBER_ACCOUNT_PROVISION
        )).thenReturn(new StaffPrincipalRef(71L, 72L, "STF-000071", "Receptionist"));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> transaction.link("MEM-000061", ACTOR_SUB, staleAccount)
        );

        assertEquals(
                "Member login identifiers changed during account provisioning, please retry",
                exception.getMessage()
        );
        verify(writer, never()).linkUserAccount(anyLong(), anyLong());
        verify(audit, never()).record(any());
    }

    @Test
    void guardedLinkConflictDoesNotWriteAudit() {
        UserAccountRef account = account("0901234567", "member@example.com");
        when(members.getByCode("MEM-000061")).thenReturn(Optional.of(member(null)));
        when(branches.findRefById(81L)).thenReturn(Optional.of(new BranchRef(81L, "HCM-01", "Central", true)));
        when(authorization.requireBranchPermission(
                ACTOR_SUB,
                "HCM-01",
                SecurityPermission.MEMBER_ACCOUNT_PROVISION
        )).thenReturn(new StaffPrincipalRef(71L, 72L, "STF-000071", "Receptionist"));
        when(members.findRefByUserAccountId(61L)).thenReturn(Optional.empty());
        when(writer.linkUserAccount(51L, 61L)).thenReturn(0);

        assertThrows(
                DomainException.class,
                () -> transaction.link("MEM-000061", ACTOR_SUB, account)
        );

        verify(audit, never()).record(any());
    }

    private static UserAccountRef account(String username, String email) {
        return new UserAccountRef(61L, KEYCLOAK_USER_ID, "MEMBER", username, email, "ACTIVE");
    }

    private static Member member(Long userAccountId) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-12T00:00:00+07:00");
        return Member.of(
                51L,
                "MEM-000061",
                userAccountId,
                "Member",
                "0901234567",
                "member@example.com",
                null,
                null,
                81L,
                false,
                MemberStatus.ACTIVE,
                now,
                now
        );
    }
}
