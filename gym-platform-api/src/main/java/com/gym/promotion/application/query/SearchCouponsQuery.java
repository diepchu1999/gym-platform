package com.gym.promotion.application.query;

import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.Locale;

public record SearchCouponsQuery(
        String authorizationBranchCode,
        CouponStatus status,
        CouponScope appliesTo,
        String keyword,
        int pageIndex,
        int size,
        String keycloakUserId
) {
    public static SearchCouponsQuery from(
            String authorizationBranchCode,
            String status,
            String appliesTo,
            String keyword,
            Integer page,
            Integer size,
            String keycloakUserId
    ) {
        int normalizedPage = page == null ? 1 : page;
        int normalizedSize = size == null ? 20 : size;
        if (normalizedPage <= 0 || normalizedSize <= 0 || normalizedSize > 100) {
            throw DomainException.validation("page must be positive and size must be 1..100");
        }
        return new SearchCouponsQuery(
                Validations.requireText(authorizationBranchCode, "authorizationBranchCode"),
                parseStatus(status),
                parseScope(appliesTo),
                keyword == null || keyword.isBlank() ? null : keyword.trim(),
                normalizedPage - 1,
                normalizedSize,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    private static CouponStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return CouponStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw DomainException.validation("status is invalid");
        }
    }

    private static CouponScope parseScope(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return CouponScope.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw DomainException.validation("appliesTo is invalid");
        }
    }
}
