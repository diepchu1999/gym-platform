package com.gym.privateroom.domain;

import com.gym.shared.error.DomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

public final class PrivateRoomPricingPolicy {
    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);

    private PrivateRoomPricingPolicy() {
    }

    public static PrivateRoomPricingQuote quote(
            int durationMinutes,
            int availableQuotaMinutes,
            BigDecimal hourlyPrice,
            String currencyCode
    ) {
        if (durationMinutes <= 0) {
            throw DomainException.validation("durationMinutes must be > 0");
        }
        if (availableQuotaMinutes < 0) {
            throw DomainException.validation("availableQuotaMinutes must be >= 0");
        }
        if (hourlyPrice == null || hourlyPrice.signum() < 0) {
            throw DomainException.validation("hourlyPrice must be >= 0");
        }
        Currency currency;
        try {
            currency = Currency.getInstance(currencyCode);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw DomainException.validation("currency is invalid: " + currencyCode);
        }
        int scale = currency.getDefaultFractionDigits();
        if (scale < 0) {
            throw DomainException.validation(
                    "currency has no supported minor unit: " + currencyCode
            );
        }

        int quotaMinutes = Math.min(durationMinutes, availableQuotaMinutes);
        int paidMinutes = durationMinutes - quotaMinutes;
        BigDecimal amount = hourlyPrice
                .multiply(BigDecimal.valueOf(paidMinutes))
                .divide(MINUTES_PER_HOUR, scale, RoundingMode.HALF_UP);
        return new PrivateRoomPricingQuote(
                quotaMinutes,
                paidMinutes,
                amount,
                currency.getCurrencyCode()
        );
    }
}
