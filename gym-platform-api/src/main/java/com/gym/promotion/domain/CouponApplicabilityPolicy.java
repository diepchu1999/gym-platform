package com.gym.promotion.domain;

import com.gym.promotion.api.CouponTarget;

public final class CouponApplicabilityPolicy {
    private CouponApplicabilityPolicy() {
    }

    public static boolean supports(CouponScope scope, CouponTarget target) {
        return switch (scope) {
            case ALL -> target == CouponTarget.PACKAGE
                    || target == CouponTarget.CLASS_PASS
                    || target == CouponTarget.PT_SESSION
                    || target == CouponTarget.POS_PRODUCT
                    || target == CouponTarget.PANTRY;
            case PACKAGE -> target == CouponTarget.PACKAGE
                    || target == CouponTarget.CLASS_PASS
                    || target == CouponTarget.PT_SESSION;
            case POS -> target == CouponTarget.POS_PRODUCT || target == CouponTarget.PANTRY;
        };
    }
}
