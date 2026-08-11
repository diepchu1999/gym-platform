package com.gym.promotion.application.port.out;

import com.gym.promotion.domain.CouponDiscountType;
import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface ReadCouponPort {
    Optional<CouponSource> findByCode(String code);

    Optional<CouponSource> lockByCode(String code);

    Optional<CouponSource> findById(long id);

    PageResponse<CouponSource> search(
            CouponStatus status,
            CouponScope appliesTo,
            String keyword,
            int pageIndex,
            int size
    );

    Optional<ReservationSource> findReservation(long orderId, long couponId);

    record CouponSource(
            long id,
            String code,
            String name,
            CouponDiscountType discountType,
            BigDecimal discountValue,
            CouponScope appliesTo,
            boolean studentDiscount,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            Integer usageLimit,
            int usedCount,
            int perMemberLimit,
            CouponStatus status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record ReservationSource(
            long id,
            long couponId,
            long memberId,
            long orderId,
            String status,
            OffsetDateTime expiresAt
    ) {
    }
}
