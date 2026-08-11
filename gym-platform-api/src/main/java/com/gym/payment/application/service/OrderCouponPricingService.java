package com.gym.payment.application.service;

import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.OrderType;
import com.gym.promotion.api.CouponApplication;
import com.gym.promotion.api.CouponApplicationRequest;
import com.gym.promotion.api.CouponPriceSnapshot;
import com.gym.promotion.api.CouponTarget;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Component
class OrderCouponPricingService {
    private final CouponApplication couponApplication;
    private final WriteCustomerOrderPort writeOrderPort;

    OrderCouponPricingService(
            CouponApplication couponApplication,
            WriteCustomerOrderPort writeOrderPort
    ) {
        this.couponApplication = couponApplication;
        this.writeOrderPort = writeOrderPort;
    }

    BigDecimal applyIfRequested(
            String couponCode,
            long memberId,
            long orderId,
            String orderCode,
            long branchId,
            OrderType orderType,
            BigDecimal subtotal,
            String currency,
            StaffPrincipalRef principal,
            OffsetDateTime appliedAt
    ) {
        if (couponCode == null) {
            return subtotal;
        }
        CouponPriceSnapshot price = couponApplication.reserveForOrder(
                new CouponApplicationRequest(
                        couponCode,
                        memberId,
                        orderId,
                        orderCode,
                        branchId,
                        target(orderType),
                        subtotal,
                        currency,
                        principal,
                        appliedAt
                )
        );
        if (writeOrderPort.applyCouponPrice(
                orderId,
                price.couponId(),
                price.subtotalAmount(),
                price.discountAmount(),
                price.totalAmount(),
                price.currency()
        ) == 0) {
            throw DomainException.conflict(
                    "Coupon price snapshot could not be attached to order " + orderCode
            );
        }
        return price.totalAmount();
    }

    private static CouponTarget target(OrderType orderType) {
        return switch (orderType) {
            case PACKAGE -> CouponTarget.PACKAGE;
            case CLASS_PASS -> CouponTarget.CLASS_PASS;
            case PT_SESSION -> CouponTarget.PT_SESSION;
            case POS_PRODUCT -> CouponTarget.POS_PRODUCT;
            case PANTRY -> CouponTarget.PANTRY;
            default -> throw DomainException.validation(
                    "Coupons do not support orderType=" + orderType
            );
        };
    }
}
