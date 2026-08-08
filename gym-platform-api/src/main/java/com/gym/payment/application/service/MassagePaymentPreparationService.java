package com.gym.payment.application.service;

import com.gym.massage.api.MassagePayableBookingRef;
import com.gym.massage.api.MassagePaymentDirectory;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Component
class MassagePaymentPreparationService {
    private final ReadCustomerOrderPort readOrderPort;
    private final MassagePaymentDirectory massageDirectory;
    private final Clock clock;

    MassagePaymentPreparationService(
            ReadCustomerOrderPort readOrderPort,
            MassagePaymentDirectory massageDirectory,
            Clock clock
    ) {
        this.readOrderPort = readOrderPort;
        this.massageDirectory = massageDirectory;
        this.clock = clock;
    }

    PreparedMassagePayment prepare(CustomerOrder order) {
        if (order.orderType() != OrderType.MASSAGE
                || order.status() != OrderStatus.PENDING_PAYMENT
                || order.memberId() == null
                || order.contractId() != null) {
            throw DomainException.validation(
                    "Payment requires a contract-free MASSAGE order in PENDING_PAYMENT"
            );
        }
        List<CustomerOrderItem> items = readOrderPort.listItems(order.id());
        if (items.size() != 1
                || items.getFirst().itemType() != OrderItemType.SESSION
                || items.getFirst().referenceId() == null
                || items.getFirst().quantity() != 1) {
            throw DomainException.validation(
                    "Massage payment requires exactly one SESSION booking item"
            );
        }

        CustomerOrderItem item = items.getFirst();
        MassagePayableBookingRef booking = massageDirectory
                .findPayableByBookingId(item.referenceId())
                .orElseThrow(() -> DomainException.notFound(
                        "Massage booking not found for order: " + order.code()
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
        return new PreparedMassagePayment(booking);
    }

    private static void requireOrderOwnsBooking(
            CustomerOrder order,
            MassagePayableBookingRef booking,
            OffsetDateTime now
    ) {
        if (booking.memberId() != order.memberId()
                || booking.branchId() != order.branchId()
                || booking.paymentOrderId() == null
                || booking.paymentOrderId() != order.id()) {
            throw DomainException.conflict(
                    "Massage order does not match its booking ownership"
            );
        }
        if (!"PENDING_PAYMENT".equals(booking.status())
                || !"PENDING_PAYMENT".equals(booking.paymentStatus())
                || booking.paymentHoldExpiresAt() == null
                || !booking.paymentHoldExpiresAt().isAfter(now)
                || !"HELD".equals(booking.paymentHoldStatus())) {
            throw DomainException.conflict(
                    "Massage booking payment hold is missing or expired"
            );
        }
    }
}
