package com.gym.promotion.application.command;

import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.Locale;

public record ChangeCouponStatusCommand(
        String code,
        CouponStatus targetStatus,
        String authorizationBranchCode,
        String keycloakUserId
) {
    public static ChangeCouponStatusCommand from(
            String code,
            String targetStatus,
            String authorizationBranchCode,
            String keycloakUserId
    ) {
        CouponStatus target;
        try {
            target = CouponStatus.valueOf(
                    Validations.requireText(targetStatus, "targetStatus")
                            .toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            throw DomainException.validation("targetStatus must be ACTIVE or PAUSED");
        }
        if (target == CouponStatus.EXPIRED) {
            throw DomainException.validation("Coupon cannot be manually set to EXPIRED");
        }
        return new ChangeCouponStatusCommand(
                Validations.requireText(code, "code").toUpperCase(Locale.ROOT),
                target,
                Validations.requireText(authorizationBranchCode, "authorizationBranchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
