package com.gym.member.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.application.command.UpdateMemberCommand;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.application.port.out.WriteMemberPort;
import com.gym.member.domain.Member;
import com.gym.member.domain.MemberStatus;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberCommandServiceTests {
    private final ReadMemberPort members = mock(ReadMemberPort.class);
    private final WriteMemberPort writer = mock(WriteMemberPort.class);
    private final BranchDirectory branches = mock(BranchDirectory.class);
    private final MemberCommandService service = new MemberCommandService(members, writer, branches);

    @Test
    void linkedMemberPhoneCannotChangeWithoutKeycloakSynchronization() {
        Member linked = member(91L);
        when(members.getByCode("MEM-000001")).thenReturn(Optional.of(linked));
        UpdateMemberCommand command = UpdateMemberCommand.from(
                null,
                "+84987654321",
                null,
                null,
                null,
                null
        );

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle("MEM-000001", command)
        );

        assertEquals(
                "Phone cannot be changed after the member login account is linked; use the Keycloak synchronization workflow",
                exception.getMessage()
        );
    }

    @Test
    void alternateFormattingOfSameLinkedPhoneIsAllowed() {
        Member linked = member(91L);
        when(members.getByCode("MEM-000001")).thenReturn(Optional.of(linked));
        when(writer.updateProfile(eq("MEM-000001"), any())).thenReturn(1);
        when(branches.findRefById(71L)).thenReturn(Optional.of(new BranchRef(71L, "HCM-01", "Central", true)));
        UpdateMemberCommand command = UpdateMemberCommand.from(
                null,
                "+84901234567",
                null,
                null,
                null,
                null
        );

        assertDoesNotThrow(() -> service.handle("MEM-000001", command));
        verify(writer).updateProfile(eq("MEM-000001"), any());
    }

    private static Member member(Long userAccountId) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-12T00:00:00+07:00");
        return Member.of(
                31L,
                "MEM-000001",
                userAccountId,
                "Member One",
                "0901234567",
                "member@example.com",
                null,
                null,
                71L,
                false,
                MemberStatus.ACTIVE,
                now,
                now
        );
    }
}
