package com.gym.security.application.service;

import com.gym.identity.api.UserAccountDirectory;
import com.gym.identity.api.UserAccountRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberPrincipalApplicationServiceTests {
    private static final UUID SUBJECT = UUID.fromString("00000000-0000-0000-0000-000000000021");

    private final UserAccountDirectory userAccounts = mock(UserAccountDirectory.class);
    private final MemberDirectory members = mock(MemberDirectory.class);
    private final MemberPrincipalApplicationService service = new MemberPrincipalApplicationService(
            userAccounts,
            members
    );

    @Test
    void resolvesOnlyTheMemberLinkedToTheJwtSubject() {
        when(userAccounts.findByKeycloakUserId(SUBJECT)).thenReturn(Optional.of(account("MEMBER", "ACTIVE")));
        when(members.findRefByUserAccountId(41L)).thenReturn(Optional.of(member(51L, "MEM-000051")));

        MemberPrincipalRef principal = service.resolveMemberPrincipal(SUBJECT.toString());

        assertEquals(51L, principal.id());
        assertEquals("MEM-000051", principal.code());
        verify(members).findRefByUserAccountId(41L);
    }

    @Test
    void rejectsStaffAccountEvenWhenTheSubjectExists() {
        when(userAccounts.findByKeycloakUserId(SUBJECT)).thenReturn(Optional.of(account("STAFF", "ACTIVE")));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.resolveMemberPrincipal(SUBJECT.toString())
        );

        assertEquals("Member account is not available", exception.getMessage());
    }

    @Test
    void rejectsMemberAccountThatIsNotLinkedToAMember() {
        when(userAccounts.findByKeycloakUserId(SUBJECT)).thenReturn(Optional.of(account("MEMBER", "ACTIVE")));
        when(members.findRefByUserAccountId(41L)).thenReturn(Optional.empty());

        assertThrows(DomainException.class, () -> service.resolveMemberPrincipal(SUBJECT.toString()));
    }

    @ParameterizedTest
    @EnumSource(value = MemberStatus.class, names = {"INACTIVE", "SUSPENDED", "BLACKLISTED"})
    void lockedMemberStatusDoesNotBlockReadOnlyPrincipalResolution(MemberStatus status) {
        when(userAccounts.findByKeycloakUserId(SUBJECT)).thenReturn(Optional.of(account("MEMBER", "ACTIVE")));
        when(members.findRefByUserAccountId(41L)).thenReturn(Optional.of(
                new MemberRef(51L, "MEM-000051", "Member", "0901234567", 71L, status)
        ));

        MemberPrincipalRef principal = service.resolveMemberPrincipal(SUBJECT.toString());

        assertEquals(status.name(), principal.status());
    }

    private static UserAccountRef account(String type, String status) {
        return new UserAccountRef(41L, SUBJECT, type, "0901234567", "member@example.com", status);
    }

    private static MemberRef member(long id, String code) {
        return new MemberRef(id, code, "Member", "0901234567", 71L, MemberStatus.ACTIVE);
    }
}
