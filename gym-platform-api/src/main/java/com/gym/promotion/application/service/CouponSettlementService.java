package com.gym.promotion.application.service;

import com.gym.promotion.api.CouponSettlement;
import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.application.port.out.WriteCouponPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
class CouponSettlementService implements CouponSettlement {
    static final String EXPIRED_RESERVATION_MESSAGE =
            "Coupon reservation has expired; create a new order or reapply the coupon "
                    + "if usages remain";

    private final ReadCouponPort readPort;
    private final WriteCouponPort writePort;

    CouponSettlementService(ReadCouponPort readPort, WriteCouponPort writePort) {
        this.readPort = readPort;
        this.writePort = writePort;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, readOnly = true)
    public void requireReservedForPayment(long orderId, long couponId, OffsetDateTime at) {
        ReadCouponPort.ReservationSource reservation = requireReservation(orderId, couponId);
        if (!"RESERVED".equals(reservation.status())
                || !reservation.expiresAt().isAfter(requireTime(at))) {
            throw DomainException.conflict(EXPIRED_RESERVATION_MESSAGE);
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void consumeReservedForPaidOrder(
            long orderId,
            long couponId,
            OffsetDateTime consumedAt
    ) {
        requireIdentifiers(orderId, couponId);
        WriteCouponPort.ConsumptionResult result = writePort.consume(
                orderId, couponId, requireTime(consumedAt)
        );
        if (result.consumed()) {
            return;
        }
        if (!result.consistent()) {
            throw DomainException.conflict(
                    "Coupon usage counter is inconsistent with its reservation"
            );
        }
        ReadCouponPort.ReservationSource reservation = requireReservation(orderId, couponId);
        if ("CONSUMED".equals(reservation.status())) {
            return;
        }
        throw DomainException.conflict(EXPIRED_RESERVATION_MESSAGE);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean releaseReservedForCancelledOrder(long orderId, OffsetDateTime releasedAt) {
        if (orderId <= 0) {
            throw DomainException.validation("orderId must be positive");
        }
        return writePort.releaseForOrder(orderId, requireTime(releasedAt)) == 1;
    }

    private ReadCouponPort.ReservationSource requireReservation(long orderId, long couponId) {
        requireIdentifiers(orderId, couponId);
        return readPort.findReservation(orderId, couponId)
                .orElseThrow(() -> DomainException.conflict(EXPIRED_RESERVATION_MESSAGE));
    }

    private static void requireIdentifiers(long orderId, long couponId) {
        if (orderId <= 0 || couponId <= 0) {
            throw DomainException.validation("orderId and couponId must be positive");
        }
    }

    private static OffsetDateTime requireTime(OffsetDateTime value) {
        if (value == null) {
            throw DomainException.validation("settlement time is required");
        }
        return value;
    }
}
