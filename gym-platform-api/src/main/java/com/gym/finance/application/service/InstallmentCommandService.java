package com.gym.finance.application.service;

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
import com.gym.payment.api.InstallmentActivationRef;
import com.gym.payment.api.InstallmentPaymentProvisioning;
import com.gym.payment.api.PaymentOrderDirectory;
import com.gym.payment.api.PaymentOrderRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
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
    private final Clock clock;

    InstallmentCommandService(
            ReadInstallmentPort readInstallmentPort,
            WriteInstallmentPort writeInstallmentPort,
            PaymentOrderDirectory paymentOrderDirectory,
            InstallmentPaymentProvisioning paymentProvisioning,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            Clock clock
    ) {
        this.readInstallmentPort = readInstallmentPort;
        this.writeInstallmentPort = writeInstallmentPort;
        this.paymentOrderDirectory = paymentOrderDirectory;
        this.paymentProvisioning = paymentProvisioning;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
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
        // TODO(P8 audit): record the principal that approved the installment.
        return refreshedDetail(context, null);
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
        // TODO(P8 audit): record the principal that rejected the installment.
        return refreshedDetail(context, null);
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
        // TODO(P8 audit): record the principal that confirmed disbursement.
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
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                permission
        );
        return new OperationContext(application, order, branch);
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
            BranchRef branch
    ) {
    }
}
