package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.payment.application.command.CreatePrivateRoomPurchaseCommand;
import com.gym.payment.application.port.in.CreatePrivateRoomPurchaseUseCase;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderType;
import com.gym.privateroom.api.PrivateRoomPayableBookingRef;
import com.gym.privateroom.api.PrivateRoomPaymentDirectory;
import com.gym.privateroom.api.PrivateRoomPaymentProvisioning;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
class PrivateRoomPurchaseCommandService implements CreatePrivateRoomPurchaseUseCase {
    private static final int MONEY_PRECISION = 14;
    private static final int MONEY_SCALE = 2;

    private final ReadCustomerOrderPort readOrderPort;
    private final WriteCustomerOrderPort writeOrderPort;
    private final PrivateRoomPaymentDirectory privateRoomDirectory;
    private final PrivateRoomPaymentProvisioning privateRoomProvisioning;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OrderDetailAssembler assembler;
    private final Clock clock;

    PrivateRoomPurchaseCommandService(
            ReadCustomerOrderPort readOrderPort,
            WriteCustomerOrderPort writeOrderPort,
            PrivateRoomPaymentDirectory privateRoomDirectory,
            PrivateRoomPaymentProvisioning privateRoomProvisioning,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OrderDetailAssembler assembler,
            Clock clock
    ) {
        this.readOrderPort = readOrderPort;
        this.writeOrderPort = writeOrderPort;
        this.privateRoomDirectory = privateRoomDirectory;
        this.privateRoomProvisioning = privateRoomProvisioning;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.clock = clock;
    }

    @Override
    @Transactional
    public OrderDetail handle(CreatePrivateRoomPurchaseCommand command) {
        PrivateRoomPayableBookingRef booking = privateRoomDirectory
                .findPayableByBookingCode(command.bookingCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Payable private-room booking not found: " + command.bookingCode()
                ));
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room booking branch no longer exists: "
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
        BigDecimal amount = requireMoney(booking.paidAmount());

        Optional<WriteCustomerOrderPort.InsertedOrder> inserted =
                writeOrderPort.insertDraft(new WriteCustomerOrderPort.NewOrder(
                        booking.memberId(),
                        booking.branchId(),
                        OrderType.PRIVATE_ROOM,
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
                        "Private room booking " + booking.bookingCode(),
                        1,
                        amount,
                        amount
                )
        ));
        BigDecimal recalculatedTotal = writeOrderPort.recalculateDraftTotal(orderId)
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room order total could not be calculated from its item"
                ));
        if (recalculatedTotal.compareTo(amount) != 0) {
            throw DomainException.conflict(
                    "Private-room order total does not match the booking snapshot"
            );
        }
        privateRoomProvisioning.claimPaymentOrder(booking.bookingId(), orderId);
        if (writeOrderPort.movePrivateRoomDraftToPendingPayment(
                inserted.get().code()
        ) == 0) {
            throw DomainException.conflict(
                    "Private-room order could not move from DRAFT to PENDING_PAYMENT"
            );
        }

        CustomerOrder created = readOrderPort.findById(orderId)
                .orElseThrow(() -> DomainException.notFound(
                        "Private-room order could not be reloaded: " + orderId
                ));
        return assembler.toDetail(
                created,
                readOrderPort.listItems(orderId),
                branch
        );
    }

    private OrderDetail replay(
            CustomerOrder existing,
            CreatePrivateRoomPurchaseCommand command,
            PrivateRoomPayableBookingRef booking,
            BranchRef branch
    ) {
        if (!command.requestFingerprint().equals(existing.requestFingerprint())
                || existing.orderType() != OrderType.PRIVATE_ROOM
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
            PrivateRoomPayableBookingRef booking,
            BranchRef branch,
            OffsetDateTime now
    ) {
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        if (!"PENDING_PAYMENT".equals(booking.status())
                || booking.paidAmount() == null
                || booking.paidAmount().signum() <= 0
                || booking.paymentHoldExpiresAt() == null
                || !booking.paymentHoldExpiresAt().isAfter(now)) {
            throw DomainException.conflict(
                    "Private-room booking is not awaiting payment within an active hold"
            );
        }
        if (booking.paymentOrderId() != null) {
            throw DomainException.conflict(
                    "Private-room booking already has a payment order"
            );
        }
        if (booking.currency() == null || !booking.currency().matches("^[A-Z]{3}$")) {
            throw DomainException.conflict(
                    "Private-room booking currency snapshot is invalid"
            );
        }
    }

    private static BigDecimal requireMoney(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw DomainException.validation("Private-room paid amount must be > 0");
        }
        BigDecimal normalized;
        try {
            normalized = amount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation(
                    "Private-room paid amount must have at most 2 decimal places"
            );
        }
        if (normalized.precision() > MONEY_PRECISION) {
            throw DomainException.validation(
                    "Private-room paid amount exceeds NUMERIC(14,2)"
            );
        }
        return normalized;
    }
}
