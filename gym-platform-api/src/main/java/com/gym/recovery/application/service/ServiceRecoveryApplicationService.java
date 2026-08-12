package com.gym.recovery.application.service;

import com.gym.audit.api.AuditRecord;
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
import com.gym.messaging.api.OutboxRecorder;
import com.gym.payment.api.ManualRefundRef;
import com.gym.payment.api.ManualRefundService;
import com.gym.privateroom.api.PrivateRoomApprovedRecovery;
import com.gym.pt.api.PtApprovedRestoration;
import com.gym.recovery.application.port.in.ManageServiceRecoveryUseCase;
import com.gym.recovery.application.port.in.QueryServiceRecoveryUseCase;
import com.gym.recovery.application.view.InterruptionRecoveryView;
import com.gym.recovery.application.view.RefundView;
import com.gym.recovery.application.view.GroupInterruptionRecoveryView;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.List;

@Service
class ServiceRecoveryApplicationService implements
        ManageServiceRecoveryUseCase,
        QueryServiceRecoveryUseCase {
    private static final String PENDING_APPROVAL = "PENDING_APPROVAL";

    private final BookingInterruptionRecovery bookingRecovery;
    private final ManualRefundService refundService;
    private final GroupClassApprovedRestoration groupClassRestoration;
    private final GroupClassIncidentDirectory groupClassIncidents;
    private final PtApprovedRestoration ptRestoration;
    private final PrivateRoomApprovedRecovery privateRoomRecovery;
    private final MassageApprovedRecovery massageRecovery;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ServiceRecoveryApplicationService(
            BookingInterruptionRecovery bookingRecovery,
            ManualRefundService refundService,
            GroupClassApprovedRestoration groupClassRestoration,
            GroupClassIncidentDirectory groupClassIncidents,
            PtApprovedRestoration ptRestoration,
            PrivateRoomApprovedRecovery privateRoomRecovery,
            MassageApprovedRecovery massageRecovery,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.bookingRecovery = bookingRecovery;
        this.refundService = refundService;
        this.groupClassRestoration = groupClassRestoration;
        this.groupClassIncidents = groupClassIncidents;
        this.ptRestoration = ptRestoration;
        this.privateRoomRecovery = privateRoomRecovery;
        this.massageRecovery = massageRecovery;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public InterruptionRecoveryView approve(
            String interruptionCode,
            String reason,
            String keycloakUserId
    ) {
        BookingInterruptionRecoveryRef before = requireInterruption(interruptionCode);
        requireStandalone(before);
        BranchRef branch = requireBranch(before.branchId());
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.BOOKING_REFUND_APPROVE
        );
        OffsetDateTime now = OffsetDateTime.now(clock);
        return approveOne(before, branch, actor, reason, now);
    }

    private InterruptionRecoveryView approveOne(
            BookingInterruptionRecoveryRef before,
            BranchRef branch,
            StaffPrincipalRef actor,
            String reason,
            OffsetDateTime now
    ) {
        BookingInterruptionRecovery.ReviewResult review = bookingRecovery.approve(
                before.interruptionCode(), actor.id(), reason, now
        );
        BookingInterruptionRecoveryRef approved = review.interruption();
        if (!review.claimed()) {
            return toView(approved, branch, findRefund(approved.interruptionCode()));
        }

        if (approved.quotaRestorationEligible()) {
            restoreEntitlement(approved, now);
        }
        ManualRefundRef refund = approved.refundEligible()
                ? createRefund(approved, actor)
                : null;
        auditInterruption(actor, before, approved, branch, "BOOKING_RECOVERY_APPROVED");
        outboxRecorder.record(
                "booking_interruption",
                approved.id(),
                "BookingRecoveryApproved",
                Map.of(
                        "eventVersion", 1,
                        "interruptionCode", approved.interruptionCode(),
                        "bookingCode", approved.bookingCode(),
                        "branchCode", branch.code(),
                        "approvedAt", now.toString()
                )
        );
        return toView(approved, branch, refund);
    }

    @Override
    @Transactional
    public InterruptionRecoveryView reject(
            String interruptionCode,
            String reason,
            String keycloakUserId
    ) {
        BookingInterruptionRecoveryRef before = requireInterruption(interruptionCode);
        requireStandalone(before);
        BranchRef branch = requireBranch(before.branchId());
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.BOOKING_REFUND_APPROVE
        );
        return rejectOne(before, branch, actor, reason, OffsetDateTime.now(clock));
    }

    private InterruptionRecoveryView rejectOne(
            BookingInterruptionRecoveryRef before,
            BranchRef branch,
            StaffPrincipalRef actor,
            String reason,
            OffsetDateTime now
    ) {
        BookingInterruptionRecovery.ReviewResult review = bookingRecovery.reject(
                before.interruptionCode(),
                actor.id(),
                reason,
                now
        );
        if (review.claimed()) {
            auditInterruption(
                    actor,
                    before,
                    review.interruption(),
                    branch,
                    "BOOKING_RECOVERY_REJECTED"
            );
        }
        return toView(review.interruption(), branch, null);
    }

    @Override
    @Transactional
    public GroupInterruptionRecoveryView approveGroup(
            String incidentCode,
            String reason,
            String keycloakUserId
    ) {
        GroupContext context = requireGroupContext(incidentCode, keycloakUserId);
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<InterruptionRecoveryView> views = context.interruptions().stream()
                .map(value -> approveOne(
                        value,
                        context.branch(),
                        context.actor(),
                        reason,
                        now
                ))
                .toList();
        return groupView(context.incident(), context.branch(), views);
    }

    @Override
    @Transactional
    public GroupInterruptionRecoveryView rejectGroup(
            String incidentCode,
            String reason,
            String keycloakUserId
    ) {
        GroupContext context = requireGroupContext(incidentCode, keycloakUserId);
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<InterruptionRecoveryView> views = context.interruptions().stream()
                .map(value -> rejectOne(
                        value,
                        context.branch(),
                        context.actor(),
                        reason,
                        now
                ))
                .toList();
        return groupView(context.incident(), context.branch(), views);
    }

    @Override
    @Transactional
    public RefundView completeRefund(
            String refundCode,
            String completionNote,
            String keycloakUserId
    ) {
        ManualRefundRef before = requireRefund(refundCode);
        BranchRef branch = requireBranch(before.branchId());
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.REFUND_SETTLE
        );
        ManualRefundService.SettlementResult result = refundService.complete(
                before.refundCode(),
                actor.id(),
                completionNote,
                OffsetDateTime.now(clock)
        );
        if (result.completedNow()) {
            ManualRefundRef completed = result.refund();
            auditRecorder.record(AuditRecord.staffAction(
                    actor,
                    "MANUAL_REFUND_COMPLETED",
                    "manual_refund",
                    completed.id(),
                    completed.refundCode(),
                    completed.branchId(),
                    refundSnapshot(before),
                    refundSnapshot(completed)
            ));
            outboxRecorder.record(
                    "manual_refund",
                    completed.id(),
                    "ManualRefundCompleted",
                    Map.of(
                            "eventVersion", 1,
                            "refundCode", completed.refundCode(),
                            "orderCode", completed.orderCode(),
                            "branchCode", branch.code(),
                            "completedAt", completed.refundedAt().toString()
                    )
            );
        }
        return toView(result.refund(), branch);
    }

    @Override
    @Transactional(readOnly = true)
    public InterruptionRecoveryView getInterruption(String code, String keycloakUserId) {
        BookingInterruptionRecoveryRef interruption = requireInterruption(code);
        BranchRef branch = requireBranch(interruption.branchId());
        authorizationService.requireBranchPermission(
                keycloakUserId, branch.code(), SecurityPermission.BOOKING_REFUND_APPROVE
        );
        return toView(interruption, branch, findRefund(interruption.interruptionCode()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InterruptionRecoveryView> findInterruptions(
            String branchCode,
            String approvalStatus,
            int pageIndex,
            int size,
            String keycloakUserId
    ) {
        BranchRef branch = requireBranch(branchCode);
        authorizationService.requireBranchPermission(
                keycloakUserId, branch.code(), SecurityPermission.BOOKING_REFUND_APPROVE
        );
        String status = approvalStatus == null ? PENDING_APPROVAL : approvalStatus;
        return bookingRecovery.findPage(branch.id(), status, pageIndex, size)
                .map(interruption -> toView(
                        interruption,
                        branch,
                        null
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public GroupInterruptionRecoveryView getGroupInterruption(
            String incidentCode,
            String keycloakUserId
    ) {
        GroupClassIncidentRef incident = requireGroupIncident(incidentCode);
        BranchRef branch = requireBranch(incident.branchId());
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.BOOKING_REFUND_APPROVE
        );
        List<InterruptionRecoveryView> children = bookingRecovery
                .findByGroupIncidentCode(incident.incidentCode())
                .stream()
                .map(value -> toView(
                        value,
                        branch,
                        findRefund(value.interruptionCode())
                ))
                .toList();
        return groupView(incident, branch, children);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GroupInterruptionRecoveryView> findGroupInterruptions(
            String branchCode,
            String approvalStatus,
            int pageIndex,
            int size,
            String keycloakUserId
    ) {
        BranchRef branch = requireBranch(branchCode);
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.BOOKING_REFUND_APPROVE
        );
        var page = bookingRecovery.findGroupPage(
                branch.id(),
                approvalStatus == null ? PENDING_APPROVAL : approvalStatus,
                pageIndex,
                size
        );
        Map<String, GroupClassIncidentRef> incidents = groupClassIncidents.findByCodes(
                        page.items().stream()
                                .map(com.gym.booking.api.GroupInterruptionRecoverySummaryRef::incidentCode)
                                .toList()
                )
                .stream()
                .collect(java.util.stream.Collectors.toMap(
                        GroupClassIncidentRef::incidentCode,
                        java.util.function.Function.identity()
                ));
        return page.map(summary -> {
            GroupClassIncidentRef incident = incidents.get(summary.incidentCode());
            if (incident == null) {
                throw DomainException.conflict(
                        "Group-class incident reference is missing: " + summary.incidentCode()
                );
            }
            return new GroupInterruptionRecoveryView(
                    incident.incidentCode(),
                    incident.classSessionCode(),
                    branch.code(),
                    incident.reason(),
                    summary.approvalStatus(),
                    summary.affectedBookings(),
                    summary.pendingBookings(),
                    incident.occurredAt(),
                    List.of()
            );
        });
    }

    @Override
    @Transactional(readOnly = true)
    public RefundView getRefund(String code, String keycloakUserId) {
        ManualRefundRef refund = requireRefund(code);
        BranchRef branch = requireBranch(refund.branchId());
        authorizationService.requireBranchPermission(
                keycloakUserId, branch.code(), SecurityPermission.REFUND_SETTLE
        );
        return toView(refund, branch);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RefundView> findRefunds(
            String branchCode,
            String status,
            int pageIndex,
            int size,
            String keycloakUserId
    ) {
        BranchRef branch = requireBranch(branchCode);
        authorizationService.requireBranchPermission(
                keycloakUserId, branch.code(), SecurityPermission.REFUND_SETTLE
        );
        String normalizedStatus = status == null ? "PENDING" : status;
        return refundService.findPage(branch.id(), normalizedStatus, pageIndex, size)
                .map(refund -> toView(refund, branch));
    }

    private ManualRefundRef createRefund(
            BookingInterruptionRecoveryRef interruption,
            StaffPrincipalRef actor
    ) {
        RefundQuote quote = refundQuote(interruption);
        return refundService.createPending(new ManualRefundService.CreateManualRefund(
                quote.orderId(),
                interruption.branchId(),
                interruption.interruptionCode(),
                actor.id(),
                quote.amount(),
                quote.currency(),
                "Approved booking interruption " + interruption.interruptionCode()
                        + ": " + interruption.reason()
        ));
    }

    private RefundQuote refundQuote(BookingInterruptionRecoveryRef interruption) {
        return switch (interruption.bookingType()) {
            case "PRIVATE_ROOM" -> privateRoomRecovery
                    .findRefundQuote(interruption.bookingId())
                    .map(value -> new RefundQuote(
                            value.orderId(), value.amount(), value.currency()
                    ))
                    .orElseThrow(() -> missingRefundQuote(interruption));
            case "MASSAGE" -> massageRecovery
                    .findRefundQuote(interruption.bookingId())
                    .map(value -> new RefundQuote(
                            value.orderId(), value.amount(), value.currency()
                    ))
                    .orElseThrow(() -> missingRefundQuote(interruption));
            default -> throw missingRefundQuote(interruption);
        };
    }

    private void restoreEntitlement(
            BookingInterruptionRecoveryRef interruption,
            OffsetDateTime restoredAt
    ) {
        switch (interruption.bookingType()) {
            case "GROUP_CLASS" -> groupClassRestoration.restore(
                    interruption.bookingId(), restoredAt
            );
            case "PT" -> ptRestoration.restore(interruption.bookingId(), restoredAt);
            case "PRIVATE_ROOM" -> privateRoomRecovery.restoreQuota(
                    interruption.bookingId(), restoredAt
            );
            case "MASSAGE" -> massageRecovery.restoreQuota(
                    interruption.bookingId(),
                    interruption.interruptionCode(),
                    restoredAt
            );
            default -> throw DomainException.conflict(
                    "Unsupported booking type for approved entitlement restoration: "
                            + interruption.bookingType()
            );
        }
    }

    private GroupContext requireGroupContext(
            String incidentCode,
            String keycloakUserId
    ) {
        GroupClassIncidentRef incident = requireGroupIncident(incidentCode);
        BranchRef branch = requireBranch(incident.branchId());
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.BOOKING_REFUND_APPROVE
        );
        List<BookingInterruptionRecoveryRef> interruptions = bookingRecovery
                .findByGroupIncidentCode(incident.incidentCode());
        return new GroupContext(incident, branch, actor, interruptions);
    }

    private GroupClassIncidentRef requireGroupIncident(String code) {
        return groupClassIncidents.findByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Class-session incident not found: " + code
                ));
    }

    private GroupInterruptionRecoveryView groupView(
            GroupClassIncidentRef incident,
            BranchRef branch,
            List<InterruptionRecoveryView> children
    ) {
        long pending = children.stream()
                .filter(value -> PENDING_APPROVAL.equals(value.approvalStatus()))
                .count();
        String status;
        if (children.isEmpty() || pending == children.size()) {
            status = PENDING_APPROVAL;
        } else if (children.stream().allMatch(
                value -> "APPROVED".equals(value.approvalStatus())
        )) {
            status = "APPROVED";
        } else if (children.stream().allMatch(
                value -> "REJECTED".equals(value.approvalStatus())
        )) {
            status = "REJECTED";
        } else {
            status = "MIXED";
        }
        return new GroupInterruptionRecoveryView(
                incident.incidentCode(),
                incident.classSessionCode(),
                branch.code(),
                incident.reason(),
                status,
                children.size(),
                Math.toIntExact(pending),
                incident.occurredAt(),
                children
        );
    }

    private static void requireStandalone(BookingInterruptionRecoveryRef interruption) {
        if (interruption.sourceGroupIncidentCode() != null) {
            throw DomainException.validation(
                    "Booking interruption " + interruption.interruptionCode()
                            + " belongs to class-session incident "
                            + interruption.sourceGroupIncidentCode()
                            + "; review it through the class-session incident endpoint"
            );
        }
    }

    private BookingInterruptionRecoveryRef requireInterruption(String code) {
        return bookingRecovery.findByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking interruption not found: " + code
                ));
    }

    private ManualRefundRef requireRefund(String code) {
        return refundService.findByCode(code)
                .orElseThrow(() -> DomainException.notFound("Refund not found: " + code));
    }

    private ManualRefundRef findRefund(String interruptionCode) {
        return refundService.findBySourceInterruption(interruptionCode).orElse(null);
    }

    private BranchRef requireBranch(long branchId) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.conflict(
                        "Recovery branch no longer exists: " + branchId
                ));
    }

    private BranchRef requireBranch(String branchCode) {
        return branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found: " + branchCode
                ));
    }

    private MemberRef requireMember(long memberId) {
        return memberDirectory.findRefById(memberId)
                .orElseThrow(() -> DomainException.conflict(
                        "Recovery member no longer exists: " + memberId
                ));
    }

    private InterruptionRecoveryView toView(
            BookingInterruptionRecoveryRef interruption,
            BranchRef branch,
            ManualRefundRef refund
    ) {
        MemberRef member = requireMember(interruption.memberId());
        return new InterruptionRecoveryView(
                interruption.interruptionCode(),
                interruption.bookingCode(),
                interruption.bookingType(),
                member.code(),
                branch.code(),
                interruption.reason(),
                interruption.resolution(),
                interruption.approvalStatus(),
                interruption.restorationEligible(),
                interruption.refundEligible(),
                interruption.quotaRestorationEligible(),
                interruption.decisionReason(),
                interruption.occurredAt(),
                interruption.reviewedAt(),
                refund == null ? null : toView(refund, branch)
        );
    }

    private static RefundView toView(ManualRefundRef refund, BranchRef branch) {
        return new RefundView(
                refund.refundCode(),
                refund.orderCode(),
                branch.code(),
                refund.sourceInterruptionCode(),
                refund.amount(),
                refund.currency(),
                refund.reason(),
                refund.status(),
                refund.completionNote(),
                refund.refundedAt(),
                refund.createdAt()
        );
    }

    private void auditInterruption(
            StaffPrincipalRef actor,
            BookingInterruptionRecoveryRef before,
            BookingInterruptionRecoveryRef after,
            BranchRef branch,
            String action
    ) {
        auditRecorder.record(AuditRecord.staffAction(
                actor,
                action,
                "booking_interruption",
                after.id(),
                after.interruptionCode(),
                after.branchId(),
                interruptionSnapshot(before, branch.code()),
                interruptionSnapshot(after, branch.code())
        ));
    }

    private static Map<String, Object> interruptionSnapshot(
            BookingInterruptionRecoveryRef interruption,
            String branchCode
    ) {
        return Map.of(
                "interruptionCode", interruption.interruptionCode(),
                "bookingCode", interruption.bookingCode(),
                "branchCode", branchCode,
                "approvalStatus", interruption.approvalStatus(),
                "reason", interruption.reason()
        );
    }

    private static Map<String, Object> refundSnapshot(ManualRefundRef refund) {
        return Map.of(
                "refundCode", refund.refundCode(),
                "orderCode", refund.orderCode(),
                "amount", refund.amount(),
                "currency", refund.currency(),
                "status", refund.status()
        );
    }

    private static DomainException missingRefundQuote(
            BookingInterruptionRecoveryRef interruption
    ) {
        return DomainException.conflict(
                "Approved interruption " + interruption.interruptionCode()
                        + " has no payable booking snapshot"
        );
    }

    private record RefundQuote(long orderId, BigDecimal amount, String currency) {
    }

    private record GroupContext(
            GroupClassIncidentRef incident,
            BranchRef branch,
            StaffPrincipalRef actor,
            List<BookingInterruptionRecoveryRef> interruptions
    ) {
    }
}
