package com.gym.recovery.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.booking.api.BookingInterruptionRecovery;
import com.gym.booking.api.BookingInterruptionRecoveryRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.api.GroupClassApprovedRestoration;
import com.gym.groupclass.api.GroupClassIncidentDirectory;
import com.gym.groupclass.api.GroupClassIncidentRef;
import com.gym.massage.api.MassageApprovedRecovery;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.payment.api.ManualRefundRef;
import com.gym.payment.api.ManualRefundService;
import com.gym.privateroom.api.PrivateRoomApprovedRecovery;
import com.gym.pt.api.PtApprovedRestoration;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServiceRecoveryApplicationServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-12T02:00:00Z");
    private static final BranchRef BRANCH = new BranchRef(11L, "HCM-Q1", "District 1", true);
    private static final StaffPrincipalRef MANAGER = new StaffPrincipalRef(
            21L, 31L, "STF-000021", "Manager"
    );

    private BookingInterruptionRecovery bookingRecovery;
    private ManualRefundService refundService;
    private GroupClassApprovedRestoration groupClassRestoration;
    private GroupClassIncidentDirectory groupClassIncidents;
    private PtApprovedRestoration ptRestoration;
    private PrivateRoomApprovedRecovery privateRoomRecovery;
    private MassageApprovedRecovery massageRecovery;
    private ServiceRecoveryApplicationService service;

    @BeforeEach
    void setUp() {
        bookingRecovery = mock(BookingInterruptionRecovery.class);
        refundService = mock(ManualRefundService.class);
        groupClassRestoration = mock(GroupClassApprovedRestoration.class);
        groupClassIncidents = mock(GroupClassIncidentDirectory.class);
        ptRestoration = mock(PtApprovedRestoration.class);
        privateRoomRecovery = mock(PrivateRoomApprovedRecovery.class);
        massageRecovery = mock(MassageApprovedRecovery.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        MemberDirectory members = mock(MemberDirectory.class);
        BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
        service = new ServiceRecoveryApplicationService(
                bookingRecovery,
                refundService,
                groupClassRestoration,
                groupClassIncidents,
                ptRestoration,
                privateRoomRecovery,
                massageRecovery,
                members,
                branches,
                authorization,
                mock(AuditRecorder.class),
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-12T02:00:00Z"), ZoneOffset.UTC)
        );
        when(branches.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(members.findRefById(41L)).thenReturn(Optional.of(new MemberRef(
                41L, "MEM-000041", "Member", "0900000041", BRANCH.id(), MemberStatus.ACTIVE
        )));
        when(authorization.requireBranchPermission(
                "manager-sub", BRANCH.code(), SecurityPermission.BOOKING_REFUND_APPROVE
        )).thenReturn(MANAGER);
    }

    @Test
    void approvingTwiceCreatesOnlyOneRefundAndRestoresQuotaOnce() {
        BookingInterruptionRecoveryRef pending = interruption("PENDING_APPROVAL");
        BookingInterruptionRecoveryRef approved = interruption("APPROVED");
        ManualRefundRef refund = refund();
        when(bookingRecovery.findByCode(pending.interruptionCode()))
                .thenReturn(Optional.of(pending), Optional.of(approved));
        when(bookingRecovery.approve(
                eq(pending.interruptionCode()), eq(MANAGER.id()), eq("Approved"), any()
        )).thenReturn(
                new BookingInterruptionRecovery.ReviewResult(approved, true),
                new BookingInterruptionRecovery.ReviewResult(approved, false)
        );
        when(privateRoomRecovery.findRefundQuote(approved.bookingId()))
                .thenReturn(Optional.of(new PrivateRoomApprovedRecovery.RefundQuote(
                        51L, new BigDecimal("300000.00"), "VND"
                )));
        when(refundService.createPending(any())).thenReturn(refund);
        when(refundService.findBySourceInterruption(approved.interruptionCode()))
                .thenReturn(Optional.of(refund));

        service.approve(pending.interruptionCode(), "Approved", "manager-sub");
        service.approve(pending.interruptionCode(), "Approved", "manager-sub");

        verify(privateRoomRecovery).restoreQuota(eq(approved.bookingId()), any());
        verify(refundService).createPending(any());
    }

    @Test
    void rejectingDoesNotRestorePrivateRoomQuotaOrCreateRefund() {
        BookingInterruptionRecoveryRef pending = interruption("PENDING_APPROVAL");
        BookingInterruptionRecoveryRef rejected = interruption("REJECTED");
        when(bookingRecovery.findByCode(pending.interruptionCode()))
                .thenReturn(Optional.of(pending));
        when(bookingRecovery.reject(
                eq(pending.interruptionCode()), eq(MANAGER.id()), eq("Rejected"), any()
        )).thenReturn(new BookingInterruptionRecovery.ReviewResult(rejected, true));

        service.reject(pending.interruptionCode(), "Rejected", "manager-sub");

        verify(privateRoomRecovery, never()).restoreQuota(any(Long.class), any());
        verify(refundService, never()).createPending(any());
    }

    @Test
    void rejectingClassSessionIncidentDoesNotRestoreAnyChildEntitlement() {
        GroupClassIncidentRef incident = new GroupClassIncidentRef(
                101L,
                "GCI-000101",
                102L,
                "GCS-000102",
                BRANCH.id(),
                "FACILITY_INCIDENT",
                103L,
                NOW.minusMinutes(10)
        );
        BookingInterruptionRecoveryRef pending = groupInterruption(
                "INT-000104",
                "PENDING_APPROVAL"
        );
        BookingInterruptionRecoveryRef rejected = groupInterruption(
                "INT-000104",
                "REJECTED"
        );
        when(groupClassIncidents.findByCode(incident.incidentCode()))
                .thenReturn(Optional.of(incident));
        when(bookingRecovery.findByGroupIncidentCode(incident.incidentCode()))
                .thenReturn(List.of(pending));
        when(bookingRecovery.reject(
                eq(pending.interruptionCode()), eq(MANAGER.id()), eq("Rejected"), any()
        )).thenReturn(new BookingInterruptionRecovery.ReviewResult(rejected, true));

        service.rejectGroup(incident.incidentCode(), "Rejected", "manager-sub");

        verify(groupClassRestoration, never()).restore(any(Long.class), any());
        verify(refundService, never()).createPending(any());
    }

    @Test
    void approvedFreeMassageCreatesCreditWithoutRefund() {
        BookingInterruptionRecoveryRef pending = massageInterruption(
                "PENDING_APPROVAL", false, true
        );
        BookingInterruptionRecoveryRef approved = massageInterruption(
                "APPROVED", false, true
        );
        when(bookingRecovery.findByCode(pending.interruptionCode()))
                .thenReturn(Optional.of(pending));
        when(bookingRecovery.approve(
                eq(pending.interruptionCode()), eq(MANAGER.id()), eq("Approved"), any()
        )).thenReturn(new BookingInterruptionRecovery.ReviewResult(approved, true));

        service.approve(pending.interruptionCode(), "Approved", "manager-sub");

        verify(massageRecovery).restoreQuota(
                eq(approved.bookingId()), eq(approved.interruptionCode()), any()
        );
        verify(refundService, never()).createPending(any());
    }

    @Test
    void approvedPaidMassageCreatesRefundWithoutRecoveryCredit() {
        BookingInterruptionRecoveryRef pending = massageInterruption(
                "PENDING_APPROVAL", true, false
        );
        BookingInterruptionRecoveryRef approved = massageInterruption(
                "APPROVED", true, false
        );
        when(bookingRecovery.findByCode(pending.interruptionCode()))
                .thenReturn(Optional.of(pending));
        when(bookingRecovery.approve(
                eq(pending.interruptionCode()), eq(MANAGER.id()), eq("Approved"), any()
        )).thenReturn(new BookingInterruptionRecovery.ReviewResult(approved, true));
        when(massageRecovery.findRefundQuote(approved.bookingId()))
                .thenReturn(Optional.of(new MassageApprovedRecovery.RefundQuote(
                        51L, new BigDecimal("300000.00"), "VND"
                )));
        when(refundService.createPending(any())).thenReturn(refund());

        service.approve(pending.interruptionCode(), "Approved", "manager-sub");

        verify(massageRecovery, never()).restoreQuota(
                anyLong(), any(), any()
        );
        verify(refundService).createPending(any());
    }

    private static BookingInterruptionRecoveryRef interruption(String approvalStatus) {
        boolean reviewed = !"PENDING_APPROVAL".equals(approvalStatus);
        return new BookingInterruptionRecoveryRef(
                61L,
                "INT-000061",
                71L,
                "BKG-000071",
                "PRIVATE_ROOM",
                41L,
                BRANCH.id(),
                "FACILITY_INCIDENT",
                "REFUND_PENDING",
                approvalStatus,
                true,
                true,
                true,
                81L,
                reviewed ? MANAGER.id() : null,
                NOW.minusMinutes(5),
                reviewed ? NOW : null,
                reviewed ? approvalStatus : null
        );
    }

    private static ManualRefundRef refund() {
        return new ManualRefundRef(
                91L,
                "RFD-000091",
                51L,
                "ORD-000051",
                BRANCH.id(),
                "INT-000061",
                new BigDecimal("300000.00"),
                "VND",
                "Approved interruption",
                "PENDING",
                MANAGER.id(),
                null,
                null,
                null,
                NOW
        );
    }

    private static BookingInterruptionRecoveryRef groupInterruption(
            String code,
            String approvalStatus
    ) {
        boolean reviewed = !"PENDING_APPROVAL".equals(approvalStatus);
        return new BookingInterruptionRecoveryRef(
                104L,
                code,
                105L,
                "BKG-000105",
                "GROUP_CLASS",
                41L,
                BRANCH.id(),
                "FACILITY_INCIDENT",
                "REFUND_PENDING",
                approvalStatus,
                true,
                true,
                true,
                106L,
                reviewed ? MANAGER.id() : null,
                NOW.minusMinutes(5),
                reviewed ? NOW : null,
                reviewed ? approvalStatus : null,
                "GCI-000101"
        );
    }

    private static BookingInterruptionRecoveryRef massageInterruption(
            String approvalStatus,
            boolean refundEligible,
            boolean quotaEligible
    ) {
        boolean reviewed = !"PENDING_APPROVAL".equals(approvalStatus);
        return new BookingInterruptionRecoveryRef(
                111L,
                "INT-000111",
                112L,
                "BKG-000112",
                "MASSAGE",
                41L,
                BRANCH.id(),
                "FACILITY_INCIDENT",
                "REFUND_PENDING",
                approvalStatus,
                true,
                refundEligible,
                quotaEligible,
                113L,
                reviewed ? MANAGER.id() : null,
                NOW.minusMinutes(5),
                reviewed ? NOW : null,
                reviewed ? approvalStatus : null
        );
    }
}
