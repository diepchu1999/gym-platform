package com.gym.promotion.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.kyc.api.KycDirectory;
import com.gym.promotion.api.CouponApplication;
import com.gym.promotion.api.CouponApplicationRequest;
import com.gym.promotion.api.CouponPriceSnapshot;
import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.application.port.out.WriteCouponPort;
import com.gym.promotion.domain.CouponApplicabilityPolicy;
import com.gym.promotion.domain.CouponPricingPolicy;
import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
class CouponApplicationService implements CouponApplication {
    private static final Duration RESERVATION_DURATION = Duration.ofMinutes(30);

    private final ReadCouponPort readPort;
    private final WriteCouponPort writePort;
    private final KycDirectory kycDirectory;
    private final AuditRecorder auditRecorder;

    CouponApplicationService(
            ReadCouponPort readPort,
            WriteCouponPort writePort,
            KycDirectory kycDirectory,
            AuditRecorder auditRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.kycDirectory = kycDirectory;
        this.auditRecorder = auditRecorder;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CouponPriceSnapshot reserveForOrder(CouponApplicationRequest request) {
        requireRequest(request);
        String couponCode = Validations.requireText(request.couponCode(), "couponCode")
                .toUpperCase(java.util.Locale.ROOT);

        // The row lock serializes all reservations for one coupon. Cleanup and the
        // guarded insert then run in later statements with a fresh READ COMMITTED snapshot.
        ReadCouponPort.CouponSource coupon = readPort.lockByCode(couponCode)
                .orElseThrow(() -> DomainException.validation(
                        "Coupon not found: " + couponCode
                ));
        writePort.releaseExpiredForCoupon(coupon.id(), request.appliedAt());
        validateCoupon(coupon, request);

        boolean studentVerified = coupon.studentDiscount()
                && kycDirectory.isStudentVerificationApproved(
                        request.memberId(), request.appliedAt()
                );
        if (coupon.studentDiscount() && !studentVerified) {
            throw DomainException.validation(
                    "Coupon requires an approved, unexpired student verification"
            );
        }

        CouponPricingPolicy.PriceBreakdown price = CouponPricingPolicy.calculate(
                request.subtotalAmount(), coupon.discountType(), coupon.discountValue()
        );
        java.time.OffsetDateTime expiresAt = request.appliedAt().plus(RESERVATION_DURATION);
        writePort.reserve(
                        new WriteCouponPort.Reservation(
                                coupon.id(),
                                request.memberId(),
                                request.orderId(),
                                price.subtotalAmount(),
                                price.discountAmount(),
                                price.totalAmount(),
                                request.currency(),
                                request.target(),
                                studentVerified,
                                request.appliedAt(),
                                expiresAt
                        )
                )
                .orElseThrow(() -> DomainException.conflict(
                        "Coupon usage limit or per-member limit has been reached: "
                                + coupon.code()
                ));

        auditRecorder.record(AuditRecord.staffAction(
                request.appliedBy(),
                "COUPON_APPLIED",
                "COUPON",
                coupon.id(),
                coupon.code(),
                request.branchId(),
                null,
                new CouponApplicationAuditSnapshot(
                        request.orderCode(),
                        request.target().name(),
                        price.subtotalAmount(),
                        price.discountAmount(),
                        price.totalAmount(),
                        request.currency(),
                        studentVerified,
                        expiresAt
                )
        ));
        return new CouponPriceSnapshot(
                coupon.id(),
                coupon.code(),
                price.subtotalAmount(),
                price.discountAmount(),
                price.totalAmount(),
                request.currency(),
                studentVerified,
                expiresAt
        );
    }

    private static void validateCoupon(
            ReadCouponPort.CouponSource coupon,
            CouponApplicationRequest request
    ) {
        if (coupon.status() != CouponStatus.ACTIVE) {
            throw DomainException.validation("Coupon is not active: " + coupon.code());
        }
        if (coupon.validFrom() != null && coupon.validFrom().isAfter(request.appliedAt())) {
            throw DomainException.validation("Coupon is not valid yet: " + coupon.code());
        }
        if (coupon.validTo() != null && !coupon.validTo().isAfter(request.appliedAt())) {
            throw DomainException.validation("Coupon has expired: " + coupon.code());
        }
        if (!CouponApplicabilityPolicy.supports(coupon.appliesTo(), request.target())) {
            throw DomainException.validation(
                    "Coupon " + coupon.code() + " does not apply to " + request.target()
            );
        }
    }

    private static void requireRequest(CouponApplicationRequest request) {
        if (request == null
                || request.memberId() <= 0
                || request.orderId() <= 0
                || request.branchId() <= 0
                || request.target() == null
                || request.subtotalAmount() == null
                || request.subtotalAmount().signum() < 0
                || request.currency() == null
                || !request.currency().matches("^[A-Z]{3}$")
                || request.appliedBy() == null
                || request.appliedAt() == null) {
            throw DomainException.validation("Coupon application request is invalid");
        }
        Validations.requireText(request.orderCode(), "orderCode");
    }

    private record CouponApplicationAuditSnapshot(
            String orderCode,
            String orderType,
            java.math.BigDecimal subtotalAmount,
            java.math.BigDecimal discountAmount,
            java.math.BigDecimal totalAmount,
            String currency,
            boolean studentEligibilityVerified,
            java.time.OffsetDateTime reservationExpiresAt
    ) {
    }
}
