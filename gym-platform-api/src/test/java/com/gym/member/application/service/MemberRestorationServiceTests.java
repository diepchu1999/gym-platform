package com.gym.member.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.application.command.RestoreMemberCommand;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.application.port.out.WriteMemberPort;
import com.gym.member.domain.Member;
import com.gym.member.domain.MemberStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberRestorationServiceTests {
    private static final BranchRef BRANCH = new BranchRef(7L, "HCM-Q1", "District 1", true);
    private static final StaffPrincipalRef MANAGER = new StaffPrincipalRef(
            8L, 9L, "STF-000008", "Manager"
    );

    private ReadMemberPort readPort;
    private WriteMemberPort writePort;
    private AuditRecorder auditRecorder;
    private MemberRestorationService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadMemberPort.class);
        writePort = mock(WriteMemberPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
        auditRecorder = mock(AuditRecorder.class);
        service = new MemberRestorationService(
                readPort, writePort, branches, authorization, auditRecorder
        );
        when(branches.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(authorization.requireBranchPermission(
                "manager-sub", BRANCH.code(), SecurityPermission.MEMBER_STATUS_RESTORE
        )).thenReturn(MANAGER);
    }

    @Test
    void blacklistedMemberCannotBeRestored() {
        Member blacklisted = member(MemberStatus.BLACKLISTED);
        when(readPort.getByCode(blacklisted.code())).thenReturn(Optional.of(blacklisted));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(
                        blacklisted.code(),
                        RestoreMemberCommand.from("Management review", "manager-sub")
                )
        );

        assertEquals(
                "Member cannot be restored from status BLACKLISTED",
                exception.getMessage()
        );
        verify(writePort, never()).restoreStatusByCode(blacklisted.code());
    }

    @Test
    void suspendedMemberRestorationWritesAuditWithRequiredReason() {
        Member suspended = member(MemberStatus.SUSPENDED);
        Member active = member(MemberStatus.ACTIVE);
        when(readPort.getByCode(suspended.code()))
                .thenReturn(Optional.of(suspended), Optional.of(active));
        when(writePort.restoreStatusByCode(suspended.code())).thenReturn(1);

        service.handle(
                suspended.code(),
                RestoreMemberCommand.from("Suspension reviewed by manager", "manager-sub")
        );

        ArgumentCaptor<AuditRecord> audit = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditRecorder).record(audit.capture());
        assertEquals("MEMBER_STATUS_RESTORED", audit.getValue().action());
        assertEquals(
                "Suspension reviewed by manager",
                ((Map<?, ?>) audit.getValue().afterSnapshot()).get("reason")
        );
        assertEquals("ACTIVE", ((Map<?, ?>) audit.getValue().afterSnapshot()).get("status"));
    }

    private static Member member(MemberStatus status) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-12T00:00:00+07:00");
        return Member.of(
                10L,
                "MEM-000010",
                null,
                "Member Ten",
                "0900000010",
                "member10@example.com",
                null,
                null,
                BRANCH.id(),
                false,
                status,
                now,
                now
        );
    }
}
