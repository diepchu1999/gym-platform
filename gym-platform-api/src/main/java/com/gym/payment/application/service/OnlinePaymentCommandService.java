package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.payment.application.command.InitiateOnlinePaymentCommand;
import com.gym.payment.application.port.in.InitiateOnlinePaymentUseCase;
import com.gym.payment.application.port.out.PaymentProviderSecurityPort;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WritePaymentPort;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class OnlinePaymentCommandService implements InitiateOnlinePaymentUseCase {
    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final ReadPaymentPort readPaymentPort;
    private final WritePaymentPort writePaymentPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final PaymentProviderSecurityPort providerSecurity;
    private final OrderPaymentPreparationService paymentPreparation;
    private final PaymentDetailAssembler assembler;
    private final OrderCouponSettlementService couponSettlement;
    private final Clock clock;

    OnlinePaymentCommandService(
            ReadCustomerOrderPort readCustomerOrderPort,
            ReadPaymentPort readPaymentPort,
            WritePaymentPort writePaymentPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            PaymentProviderSecurityPort providerSecurity,
            OrderPaymentPreparationService paymentPreparation,
            PaymentDetailAssembler assembler,
            OrderCouponSettlementService couponSettlement,
            Clock clock
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.readPaymentPort = readPaymentPort;
        this.writePaymentPort = writePaymentPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.providerSecurity = providerSecurity;
        this.paymentPreparation = paymentPreparation;
        this.assembler = assembler;
        this.couponSettlement = couponSettlement;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PaymentDetail handle(InitiateOnlinePaymentCommand command) {
        CustomerOrder order = readCustomerOrderPort.findByCode(command.orderCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Order not found: " + command.orderCode()
                ));
        BranchRef branch = branchDirectory.findRefById(order.branchId())
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found for order: " + order.code()
                ));
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PAYMENT_INITIATE
        );
        providerSecurity.requireConfigured(command.provider());

        Optional<ReadPaymentPort.PaymentSource> existing =
                readPaymentPort.findByIdempotencyKey(command.idempotencyKey());
        if (existing.isPresent()) {
            return replay(existing.get(), command, order, branch);
        }
        paymentPreparation.prepare(order);
        couponSettlement.requirePayableIfPresent(order, OffsetDateTime.now(clock));

        Optional<WritePaymentPort.InsertedPayment> inserted = writePaymentPort.insertPending(
                new WritePaymentPort.NewPayment(
                        order.id(),
                        PaymentMethod.ONLINE,
                        command.provider(),
                        command.idempotencyKey(),
                        order.totalAmount(),
                        order.currency()
                )
        );
        if (inserted.isEmpty()) {
            Optional<ReadPaymentPort.PaymentSource> concurrentWinner =
                    readPaymentPort.findByIdempotencyKey(command.idempotencyKey());
            if (concurrentWinner.isPresent()) {
                return replay(concurrentWinner.get(), command, order, branch);
            }
            ReadPaymentPort.PaymentSource live = readPaymentPort.findLiveByOrderId(order.id())
                    .orElseThrow(() -> DomainException.conflict(
                            "Payment creation is still in progress; please retry"
                    ));
            throw DomainException.conflict(
                    "Order already has a live payment: " + live.payment().code()
            );
        }
        ReadPaymentPort.PaymentSource created = readPaymentPort.findById(inserted.get().id())
                .orElseThrow(() -> DomainException.notFound(
                        "Online payment could not be reloaded: " + inserted.get().code()
                ));
        return assembler.toDetail(created, branch);
    }

    private PaymentDetail replay(
            ReadPaymentPort.PaymentSource existing,
            InitiateOnlinePaymentCommand command,
            CustomerOrder order,
            BranchRef branch
    ) {
        boolean sameRequest = existing.payment().orderId() == order.id()
                && existing.payment().method() == PaymentMethod.ONLINE
                && command.provider().equals(existing.payment().provider());
        if (!sameRequest) {
            throw DomainException.conflict(
                    "Idempotency-Key has already been used for a different payment request"
            );
        }
        PaymentAmountPolicy.requireExactMatch(
                order.totalAmount(),
                order.currency(),
                existing.payment().amount(),
                existing.payment().currency()
        );
        if (existing.payment().status() != PaymentStatus.PENDING_PAYMENT
                && existing.payment().status() != PaymentStatus.PAID
                && existing.payment().status() != PaymentStatus.FAILED
                && existing.payment().status() != PaymentStatus.EXPIRED) {
            throw DomainException.conflict("Online payment is not replayable");
        }
        return assembler.toDetail(existing, branch);
    }
}
