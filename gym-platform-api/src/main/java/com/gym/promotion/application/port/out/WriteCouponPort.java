package com.gym.promotion.application.port.out;

import com.gym.promotion.api.CouponTarget;
import com.gym.promotion.domain.CouponDiscountType;
import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface WriteCouponPort {
    InsertedCoupon insert(NewCoupon coupon);

    int update(CouponUpdate coupon);

    int updateStatus(long couponId, CouponStatus expected, CouponStatus target);

    int releaseExpiredForCoupon(long couponId, OffsetDateTime releasedAt);

    int releaseNextExpiredBatch(OffsetDateTime releasedAt, int batchSize);

    Optional<InsertedReservation> reserve(Reservation reservation);

    ConsumptionResult consume(long orderId, long couponId, OffsetDateTime consumedAt);

    int releaseForOrder(long orderId, OffsetDateTime releasedAt);

    record NewCoupon(
            String code,
            String name,
            CouponDiscountType discountType,
            BigDecimal discountValue,
            CouponScope appliesTo,
            boolean studentDiscount,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            Integer usageLimit,
            int perMemberLimit
    ) {
    }

    record CouponUpdate(
            long id,
            String name,
            CouponDiscountType discountType,
            BigDecimal discountValue,
            CouponScope appliesTo,
            boolean studentDiscount,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            Integer usageLimit,
            int perMemberLimit
    ) {
    }

    record InsertedCoupon(long id, String code) {
    }

    record Reservation(
            long couponId,
            long memberId,
            long orderId,
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            String currency,
            CouponTarget orderType,
            boolean studentEligibilityVerified,
            OffsetDateTime reservedAt,
            OffsetDateTime expiresAt
    ) {
    }

    record InsertedReservation(long id) {
    }

    record ConsumptionResult(int claimedReservations, int updatedCoupons) {
        public boolean consumed() {
            return claimedReservations == 1 && updatedCoupons == 1;
        }

        public boolean consistent() {
            return claimedReservations == updatedCoupons;
        }
    }
}
