package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.massage.api.MassagePayableBookingRef;
import com.gym.massage.api.MassagePaymentDirectory;
import com.gym.massage.api.MassagePaymentProvisioning;
import com.gym.payment.application.command.CreateMassagePurchaseCommand;
import com.gym.payment.application.port.in.CreateMassagePurchaseUseCase;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
class MassagePurchaseCommandService implements CreateMassagePurchaseUseCase {
    private final ReadCustomerOrderPort readOrderPort;
    private final WriteCustomerOrderPort writeOrderPort;
    private final MassagePaymentDirectory massageDirectory;
    private final MassagePaymentProvisioning massageProvisioning;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OrderDetailAssembler assembler;
    private final Clock clock;

    MassagePurchaseCommandService(
            ReadCustomerOrderPort readOrderPort,
            WriteCustomerOrderPort writeOrderPort,
            MassagePaymentDirectory massageDirectory,
            MassagePaymentProvisioning massageProvisioning,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OrderDetailAssembler assembler,
            Clock clock
    ) {
        this.readOrderPort = readOrderPort;
        this.writeOrderPort = writeOrderPort;
        this.massageDirectory = massageDirectory;
        this.massageProvisioning = massageProvisioning;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.clock = clock;
    }

    @Override
    @Transactional
    public OrderDetail handle(CreateMassagePurchaseCommand command) {
        MassagePayableBookingRef booking = massageDirectory
                .findPayableByBookingCode(command.bookingCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Payable massage booking not found: " + command.bookingCode()
                ));
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage booking branch no longer exists: "
                                + booking.bookingCode()
                ));
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PACKAGE_SELL
        );

        Optional<CustomerOrder> existing = readOrderPort.findByIdempotencyKey(
                command.idempotencyKey()
        );
        if (existing.isPresent()) {
            return replay(existing.get(), command, booking, branch);
        }
        requirePayable(booking, branch, OffsetDateTime.now(clock));
        BigDecimal amount = PaymentAmountPolicy.requireExactMatch(
                booking.paidAmount(),
                booking.currency(),
                booking.paidAmount(),
                booking.currency()
        );

        Optional<WriteCustomerOrderPort.InsertedOrder> inserted =
                writeOrderPort.insertDraft(new WriteCustomerOrderPort.NewOrder(
                        booking.memberId(),
                        booking.branchId(),
                        OrderType.MASSAGE,
                        booking.currency(),
                        command.idempotencyKey(),
                        command.requestFingerprint()
                ));
        if (inserted.isEmpty()) {
            CustomerOrder concurrentWinner = readOrderPort.findByIdempotencyKey(
                            command.idempotencyKey()
                    )
                    .orElseThrow(() -> DomainException.conflict(
                            "Idempotent order creation is still in progress; please retry"
                    ));
            return replay(concurrentWinner, command, booking, branch);
        }

        long orderId = inserted.get().id();
        writeOrderPort.insertItems(orderId, List.of(
                new WriteCustomerOrderPort.NewOrderItem(
                        OrderItemType.SESSION,
                        booking.bookingId(),
                        "Massage service " + booking.serviceName()
                                + " (" + booking.serviceCode() + ") for booking "
                                + booking.bookingCode(),
                        1,
                        amount,
                        amount
                )
        ));
        BigDecimal recalculatedTotal = writeOrderPort.recalculateDraftTotal(orderId)
                .orElseThrow(() -> DomainException.conflict(
                        "Massage order total could not be calculated from its item"
                ));
        if (recalculatedTotal.compareTo(amount) != 0) {
            throw DomainException.conflict(
                    "Massage order total does not match the booking snapshot"
            );
        }
        massageProvisioning.claimPaymentOrder(booking.bookingId(), orderId);
        if (writeOrderPort.moveMassageDraftToPendingPayment(
                inserted.get().code()
        ) == 0) {
            throw DomainException.conflict(
                    "Massage order could not move from DRAFT to PENDING_PAYMENT"
            );
        }

        CustomerOrder created = readOrderPort.findById(orderId)
                .orElseThrow(() -> DomainException.notFound(
                        "Massage order could not be reloaded: " + orderId
                ));
        return assembler.toDetail(
                created,
                readOrderPort.listItems(orderId),
                branch
        );
    }

    private OrderDetail replay(
            CustomerOrder existing,
            CreateMassagePurchaseCommand command,
            MassagePayableBookingRef booking,
            BranchRef branch
    ) {
        if (!command.requestFingerprint().equals(existing.requestFingerprint())
                || existing.orderType() != OrderType.MASSAGE
                || booking.paymentOrderId() == null
                || booking.paymentOrderId() != existing.id()) {
            throw DomainException.conflict(
                    "Idempotency-Key has already been used for a different request"
            );
        }
        return assembler.toDetail(
                existing,
                readOrderPort.listItems(existing.id()),
                branch
        );
    }

    private static void requirePayable(
            MassagePayableBookingRef booking,
            BranchRef branch,
            OffsetDateTime now
    ) {
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        if (!"PENDING_PAYMENT".equals(booking.status())
                || !"PENDING_PAYMENT".equals(booking.paymentStatus())
                || booking.paidAmount() == null
                || booking.paidAmount().signum() <= 0
                || booking.paymentHoldExpiresAt() == null
                || !booking.paymentHoldExpiresAt().isAfter(now)
                || !"HELD".equals(booking.paymentHoldStatus())) {
            throw DomainException.conflict(
                    "Massage booking is not awaiting payment within an active hold"
            );
        }
        if (booking.paymentOrderId() != null) {
            throw DomainException.conflict(
                    "Massage booking already has a payment order"
            );
        }
        if (booking.currency() == null || !booking.currency().matches("^[A-Z]{3}$")) {
            throw DomainException.conflict(
                    "Massage booking currency snapshot is invalid"
            );
        }
    }
}
