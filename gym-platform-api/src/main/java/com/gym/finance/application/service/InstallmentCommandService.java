package com.gym.finance.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.finance.application.command.ApproveInstallmentCommand;
import com.gym.finance.application.command.CreateInstallmentCommand;
import com.gym.finance.application.command.InstallmentActionCommand;
import com.gym.finance.application.command.RejectInstallmentCommand;
import com.gym.finance.application.port.in.ManageInstallmentUseCase;
import com.gym.finance.application.port.out.ReadInstallmentPort;
import com.gym.finance.application.port.out.WriteInstallmentPort;
import com.gym.finance.application.view.InstallmentDetail;
import com.gym.finance.domain.InstallmentApplication;
import com.gym.finance.domain.InstallmentPaymentPolicy;
import com.gym.finance.domain.InstallmentStatus;
import com.gym.payment.api.InstallmentActivationRef;
import com.gym.payment.api.InstallmentPaymentProvisioning;
import com.gym.payment.api.PaymentOrderDirectory;
import com.gym.payment.api.PaymentOrderRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class InstallmentCommandService implements ManageInstallmentUseCase {
    private final ReadInstallmentPort readInstallmentPort;
    private final WriteInstallmentPort writeInstallmentPort;
    private final PaymentOrderDirectory paymentOrderDirectory;
    private final InstallmentPaymentProvisioning paymentProvisioning;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    InstallmentCommandService(
            ReadInstallmentPort readInstallmentPort,
            WriteInstallmentPort writeInstallmentPort,
            PaymentOrderDirectory paymentOrderDirectory,
            InstallmentPaymentProvisioning paymentProvisioning,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readInstallmentPort = readInstallmentPort;
        this.writeInstallmentPort = writeInstallmentPort;
        this.paymentOrderDirectory = paymentOrderDirectory;
        this.paymentProvisioning = paymentProvisioning;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public InstallmentDetail create(CreateInstallmentCommand command) {
        PaymentOrderRef order = paymentOrderDirectory.findRefByCode(command.orderCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Order not found: " + command.orderCode()
                ));
        BranchRef branch = requireBranch(order);
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.INSTALLMENT_CREATE
        );

        // This validates signed contract, order state, package type, and installmentAllowed.
        paymentProvisioning.requireEligibleCandidate(order.id());
        WriteInstallmentPort.InsertedInstallment inserted = writeInstallmentPort.insertDraft(
                        new WriteInstallmentPort.NewInstallment(
                                order.id(),
                                command.provider(),
                                order.totalAmount()
                        )
                )
                .orElseThrow(() -> existingApplicationConflict(order.id()));
        return toDetail(reload(inserted.code()), order, branch, null);
    }

    @Override
    @Transactional
    public InstallmentDetail submit(InstallmentActionCommand command) {
        OperationContext context = requireContext(
                command.applicationCode(),
                command.keycloakUserId(),
                SecurityPermission.INSTALLMENT_CREATE
        );
        if (writeInstallmentPort.submit(
                context.application().code(),
                OffsetDateTime.now(clock)
        ) == 0) {
            throw invalidTransition(context.application(), "SUBMITTED");
        }
        return refreshedDetail(context, null);
    }

    @Override
    @Transactional
    public InstallmentDetail markPendingProviderApproval(
            InstallmentActionCommand command
    ) {
        OperationContext context = requireManagedContext(command);
        if (writeInstallmentPort.markPendingProviderApproval(
                context.application().code()
        ) == 0) {
            throw invalidTransition(context.application(), "PENDING_PROVIDER_APPROVAL");
        }
        return refreshedDetail(context, null);
    }

    @Override
    @Transactional
    public InstallmentDetail approve(ApproveInstallmentCommand command) {
        OperationContext context = requireContext(
                command.applicationCode(),
                command.keycloakUserId(),
                SecurityPermission.INSTALLMENT_MANAGE
        );
        if (writeInstallmentPort.approve(
                context.application().code(),
                command.providerApplicationCode(),
                OffsetDateTime.now(clock)
        ) == 0) {
            throw invalidTransition(context.application(), "APPROVED");
        }
        InstallmentApplication approved = reload(context.application().code());
        recordAudit(context, approved, "INSTALLMENT_APPROVED", null);
        return toDetail(approved, context.order(), context.branch(), null);
    }

    @Override
    @Transactional
    public InstallmentDetail reject(RejectInstallmentCommand command) {
        OperationContext context = requireContext(
                command.applicationCode(),
                command.keycloakUserId(),
                SecurityPermission.INSTALLMENT_MANAGE
        );
        if (writeInstallmentPort.reject(
                context.application().code(),
                command.reason()
        ) == 0) {
            throw invalidTransition(context.application(), "REJECTED");
        }
        InstallmentApplication rejected = reload(context.application().code());
        recordAudit(context, rejected, "INSTALLMENT_REJECTED", null);
        return toDetail(rejected, context.order(), context.branch(), null);
    }

    @Override
    @Transactional
    public InstallmentDetail disburse(InstallmentActionCommand command) {
        OperationContext context = requireManagedContext(command);

        // Re-check BR-044 and all payable-order invariants at the money boundary.
        paymentProvisioning.requireEligibleCandidate(context.order().id());
        if (context.application().amount().compareTo(context.order().totalAmount()) != 0) {
            throw DomainException.conflict(
                    "Installment amount does not match the order total"
            );
        }
        if (writeInstallmentPort.disburse(context.application().code()) == 0) {
            throw invalidTransition(context.application(), "DISBURSED");
        }
        InstallmentApplication disbursed = reload(context.application().code());
        InstallmentPaymentPolicy.requirePaymentEffective(disbursed.status());

        InstallmentActivationRef activation = paymentProvisioning.activateDisbursed(
                context.order().id(),
                disbursed.code(),
                disbursed.provider(),
                OffsetDateTime.now(clock)
        );
        recordAudit(context, disbursed, "INSTALLMENT_DISBURSED", activation.paymentCode());
        return toDetail(
                disbursed,
                context.order(),
                context.branch(),
                activation.paymentCode()
        );
    }

    private OperationContext requireManagedContext(InstallmentActionCommand command) {
        return requireContext(
                command.applicationCode(),
                command.keycloakUserId(),
                SecurityPermission.INSTALLMENT_MANAGE
        );
    }

    private OperationContext requireContext(
            String applicationCode,
            String keycloakUserId,
            SecurityPermission permission
    ) {
        InstallmentApplication application = reload(applicationCode);
        PaymentOrderRef order = paymentOrderDirectory.findRefById(application.orderId())
                .orElseThrow(() -> DomainException.notFound(
                        "Order not found for installment: " + application.code()
                ));
        BranchRef branch = requireBranch(order);
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                permission
        );
        return new OperationContext(application, order, branch, actor);
    }

    private BranchRef requireBranch(PaymentOrderRef order) {
        return branchDirectory.findRefById(order.branchId())
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found for order: " + order.code()
                ));
    }

    private InstallmentApplication reload(String applicationCode) {
        return readInstallmentPort.findByCode(applicationCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Installment application not found: " + applicationCode
                ));
    }

    private DomainException existingApplicationConflict(long orderId) {
        String existingCode = readInstallmentPort.findLiveByOrderId(orderId)
                .map(InstallmentApplication::code)
                .orElse("unknown");
        return DomainException.conflict(
                "Order already has a live installment application: " + existingCode
        );
    }

    private InstallmentDetail refreshedDetail(
            OperationContext context,
            String paymentCode
    ) {
        return toDetail(
                reload(context.application().code()),
                context.order(),
                context.branch(),
                paymentCode
        );
    }

    private void recordAudit(
            OperationContext context,
            InstallmentApplication after,
            String action,
            String paymentCode
    ) {
        auditRecorder.record(AuditRecord.staffAction(
                context.actor(),
                action,
                "INSTALLMENT_APPLICATION",
                after.id(),
                after.code(),
                context.branch().id(),
                InstallmentAuditSnapshot.from(context.application(), context.order().code(), null),
                InstallmentAuditSnapshot.from(after, context.order().code(), paymentCode)
        ));
    }

    private static DomainException invalidTransition(
            InstallmentApplication application,
            String targetStatus
    ) {
        return DomainException.conflict(
                "Installment application could not move from "
                        + application.status() + " to " + targetStatus
        );
    }

    private static InstallmentDetail toDetail(
            InstallmentApplication application,
            PaymentOrderRef order,
            BranchRef branch,
            String paymentCode
    ) {
        return new InstallmentDetail(
                application.code(),
                order.code(),
                branch.code(),
                branch.name(),
                application.provider(),
                application.status().name(),
                application.providerApplicationCode(),
                application.amount(),
                order.currency(),
                paymentCode,
                application.submittedAt(),
                application.approvedAt(),
                application.rejectedReason(),
                application.createdAt(),
                application.updatedAt()
        );
    }

    private record OperationContext(
            InstallmentApplication application,
            PaymentOrderRef order,
            BranchRef branch,
            StaffPrincipalRef actor
    ) {
    }

    private record InstallmentAuditSnapshot(
            InstallmentStatus status,
            String orderCode,
            String provider,
            String providerApplicationCode,
            java.math.BigDecimal amount,
            String paymentCode,
            boolean rejectionReasonProvided
    ) {
        private static InstallmentAuditSnapshot from(
                InstallmentApplication application,
                String orderCode,
                String paymentCode
        ) {
            return new InstallmentAuditSnapshot(
                    application.status(),
                    orderCode,
                    application.provider(),
                    application.providerApplicationCode(),
                    application.amount(),
                    paymentCode,
                    application.rejectedReason() != null
            );
        }
    }
}
