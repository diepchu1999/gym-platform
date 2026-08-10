package com.gym.payment.application.service;

import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.privateroom.api.PrivateRoomPayableBookingRef;
import com.gym.privateroom.api.PrivateRoomPaymentDirectory;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Component
class PrivateRoomPaymentPreparationService {
    private final ReadCustomerOrderPort readOrderPort;
    private final PrivateRoomPaymentDirectory privateRoomDirectory;
    private final Clock clock;

    PrivateRoomPaymentPreparationService(
            ReadCustomerOrderPort readOrderPort,
            PrivateRoomPaymentDirectory privateRoomDirectory,
            Clock clock
    ) {
        this.readOrderPort = readOrderPort;
        this.privateRoomDirectory = privateRoomDirectory;
        this.clock = clock;
    }

    PreparedPrivateRoomPayment prepare(CustomerOrder order) {
        if (order.orderType() != OrderType.PRIVATE_ROOM
                || order.status() != OrderStatus.PENDING_PAYMENT
                || order.memberId() == null
                || order.contractId() != null) {
            throw DomainException.validation(
                    "Payment requires a contract-free PRIVATE_ROOM order in PENDING_PAYMENT"
            );
        }
        List<CustomerOrderItem> items = readOrderPort.listItems(order.id());
        if (items.size() != 1
                || items.getFirst().itemType() != OrderItemType.SESSION
                || items.getFirst().referenceId() == null
                || items.getFirst().quantity() != 1) {
            throw DomainException.validation(
                    "Private-room payment requires exactly one SESSION booking item"
            );
        }

        CustomerOrderItem item = items.getFirst();
        PrivateRoomPayableBookingRef booking = privateRoomDirectory
                .findPayableByBookingId(item.referenceId())
                .orElseThrow(() -> DomainException.notFound(
                        "Private-room booking not found for order: " + order.code()
                ));
        requireOrderOwnsBooking(order, booking, OffsetDateTime.now(clock));
        BigDecimal lineAmount = item.unitPrice().multiply(
                BigDecimal.valueOf(item.quantity())
        );
        PaymentAmountPolicy.requireExactMatch(
                order.totalAmount(),
                order.currency(),
                lineAmount,
                order.currency()
        );
        PaymentAmountPolicy.requireExactMatch(
                order.totalAmount(),
                order.currency(),
                booking.paidAmount(),
                booking.currency()
        );
        return new PreparedPrivateRoomPayment(booking);
    }

    private static void requireOrderOwnsBooking(
            CustomerOrder order,
            PrivateRoomPayableBookingRef booking,
            OffsetDateTime now
    ) {
        if (booking.memberId() != order.memberId()
                || booking.branchId() != order.branchId()
                || booking.paymentOrderId() == null
                || booking.paymentOrderId() != order.id()) {
            throw DomainException.conflict(
                    "Private-room order does not match its booking ownership"
            );
        }
        if (!"PENDING_PAYMENT".equals(booking.status())
                || booking.paymentHoldExpiresAt() == null
                || !booking.paymentHoldExpiresAt().isAfter(now)) {
            throw DomainException.conflict(
                    "Private-room booking payment hold is missing or expired"
            );
        }
    }
}
