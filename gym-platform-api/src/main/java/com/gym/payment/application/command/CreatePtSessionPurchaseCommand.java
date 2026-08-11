package com.gym.payment.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record CreatePtSessionPurchaseCommand(
        String memberCode,
        String branchCode,
        String packagePlanCode,
        int quantity,
        String couponCode,
        String idempotencyKey,
        String requestFingerprint,
        String keycloakUserId
) {
    private static final int IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    public static CreatePtSessionPurchaseCommand from(
            String memberCode,
            String branchCode,
            String packagePlanCode,
            Integer quantity,
            String idempotencyKey,
            String keycloakUserId
    ) {
        return from(
                memberCode, branchCode, packagePlanCode, quantity,
                null, idempotencyKey, keycloakUserId
        );
    }

    public static CreatePtSessionPurchaseCommand from(
            String memberCode,
            String branchCode,
            String packagePlanCode,
            Integer quantity,
            String couponCode,
            String idempotencyKey,
            String keycloakUserId
    ) {
        String normalizedMemberCode = Validations.requireText(memberCode, "memberCode");
        String normalizedBranchCode = Validations.requireText(branchCode, "branchCode");
        String normalizedPackagePlanCode = Validations.requireText(
                packagePlanCode,
                "packagePlanCode"
        );
        int normalizedQuantity = Validations.requirePositive(quantity, "quantity");
        String normalizedCouponCode = CouponCodes.normalizeOptional(couponCode);
        if (normalizedQuantity != 1) {
            throw DomainException.validation(
                    "quantity must be exactly 1 for PT-session purchases"
            );
        }
        String normalizedIdempotencyKey = Validations.requireText(
                idempotencyKey,
                "Idempotency-Key"
        );
        if (normalizedIdempotencyKey.length() > IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw DomainException.validation("Idempotency-Key must not exceed 100 characters");
        }
        return new CreatePtSessionPurchaseCommand(
                normalizedMemberCode,
                normalizedBranchCode,
                normalizedPackagePlanCode,
                normalizedQuantity,
                normalizedCouponCode,
                normalizedIdempotencyKey,
                PackagePurchaseFingerprint.hash(
                        normalizedMemberCode,
                        normalizedBranchCode,
                        normalizedPackagePlanCode,
                        normalizedQuantity,
                        normalizedCouponCode
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
