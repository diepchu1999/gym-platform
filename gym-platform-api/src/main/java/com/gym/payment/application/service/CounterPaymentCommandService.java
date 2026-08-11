package com.gym.payment.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.payment.application.command.RecordCounterPaymentCommand;
import com.gym.payment.application.port.in.RecordCounterPaymentUseCase;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WritePaymentPort;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.payment.domain.PaymentStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

@Service
class CounterPaymentCommandService implements RecordCounterPaymentUseCase {
    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final ReadPaymentPort readPaymentPort;
    private final WritePaymentPort writePaymentPort;
    private final BranchDirectory branchDirectory;
    private final OrderPaymentPreparationService paymentPreparation;
    private final PaidOrderActivationService paidOrderActivation;
    private final BranchAuthorizationService authorizationService;
    private final PaymentDetailAssembler assembler;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    CounterPaymentCommandService(
            ReadCustomerOrderPort readCustomerOrderPort,
            ReadPaymentPort readPaymentPort,
            WritePaymentPort writePaymentPort,
            BranchDirectory branchDirectory,
            OrderPaymentPreparationService paymentPreparation,
            PaidOrderActivationService paidOrderActivation,
            BranchAuthorizationService authorizationService,
            PaymentDetailAssembler assembler,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.readPaymentPort = readPaymentPort;
        this.writePaymentPort = writePaymentPort;
        this.branchDirectory = branchDirectory;
        this.paymentPreparation = paymentPreparation;
        this.paidOrderActivation = paidOrderActivation;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PaymentDetail handle(RecordCounterPaymentCommand command) {
        CustomerOrder order = requireOrder(command.orderCode());
        BranchRef branch = requireBranch(order);
        StaffPrincipalRef principal = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PAYMENT_RECORD
        );

        Optional<ReadPaymentPort.PaymentSource> replay =
                readPaymentPort.findByIdempotencyKey(command.idempotencyKey());
        if (replay.isPresent()) {
            return replay(replay.get(), command, order, branch);
        }

        PreparedOrderPayment prepared = paymentPreparation.prepareCounter(
                order, principal.id()
        );
        OffsetDateTime activatedAt = OffsetDateTime.now(clock);

        Optional<WritePaymentPort.InsertedPayment> inserted = writePaymentPort.insertPending(
                new WritePaymentPort.NewPayment(
                        order.id(),
                        command.paymentMethod(),
                        null,
                        command.idempotencyKey(),
                        order.totalAmount(),
                        order.currency()
                )
        );
        if (inserted.isEmpty()) {
            return resolveConcurrentInsert(command, order, branch);
        }
        WritePaymentPort.InsertedPayment payment = inserted.get();
        if (writePaymentPort.markPendingPaid(payment.code(), activatedAt) == 0) {
            throw DomainException.conflict(
                    "Payment could not move from PENDING_PAYMENT to PAID"
            );
        }
        ReadPaymentPort.PaymentSource paid = paidOrderActivation.activate(
                order,
                payment.id(),
                prepared,
                activatedAt,
                Map.of("recordedByEmployeeCode", principal.employeeCode())
        );
        auditRecorder.record(AuditRecord.staffAction(
                principal,
                "COUNTER_PAYMENT_CONFIRMED",
                "PAYMENT",
                paid.payment().id(),
                paid.payment().code(),
                branch.id(),
                new PaymentAuditSnapshot(
                        paid.orderCode(),
                        PaymentStatus.PENDING_PAYMENT,
                        paid.payment().amount(),
                        paid.payment().currency(),
                        null
                ),
                new PaymentAuditSnapshot(
                        paid.orderCode(),
                        paid.payment().status(),
                        paid.payment().amount(),
                        paid.payment().currency(),
                        paid.payment().paidAt()
                )
        ));
        return assembler.toDetail(paid, branch);
    }

    private PaymentDetail resolveConcurrentInsert(
            RecordCounterPaymentCommand command,
            CustomerOrder order,
            BranchRef branch
    ) {
        Optional<ReadPaymentPort.PaymentSource> sameRequest =
                readPaymentPort.findByIdempotencyKey(command.idempotencyKey());
        if (sameRequest.isPresent()) {
            return replay(sameRequest.get(), command, order, branch);
        }
        ReadPaymentPort.PaymentSource live = readPaymentPort.findLiveByOrderId(order.id())
                .orElseThrow(() -> DomainException.conflict(
                        "Payment creation is still in progress; please retry"
                ));
        throw DomainException.conflict(
                "Order already has a live payment: " + live.payment().code()
        );
    }

    private PaymentDetail replay(
            ReadPaymentPort.PaymentSource existing,
            RecordCounterPaymentCommand command,
            CustomerOrder order,
            BranchRef branch
    ) {
        boolean sameRequest = existing.payment().orderId() == order.id()
                && existing.payment().method() == command.paymentMethod();
        if (!sameRequest) {
            throw DomainException.conflict(
                    "Idempotency-Key has already been used for a different payment request"
            );
        }
        PaymentAmountPolicy.requireExactMatch(
                order.totalAmount(), order.currency(),
                existing.payment().amount(), existing.payment().currency()
        );
        if (existing.payment().status() != PaymentStatus.PAID) {
            throw DomainException.conflict(
                    "Idempotent counter payment is not in PAID status"
            );
        }
        return assembler.toDetail(existing, branch);
    }

    private CustomerOrder requireOrder(String orderCode) {
        return readCustomerOrderPort.findByCode(orderCode)
                .orElseThrow(() -> DomainException.notFound("Order not found: " + orderCode));
    }

    private BranchRef requireBranch(CustomerOrder order) {
        return branchDirectory.findRefById(order.branchId())
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found for order: " + order.code()
                ));
    }

    private record PaymentAuditSnapshot(
            String orderCode,
            PaymentStatus status,
            java.math.BigDecimal amount,
            String currency,
            OffsetDateTime paidAt
    ) {
    }

}
