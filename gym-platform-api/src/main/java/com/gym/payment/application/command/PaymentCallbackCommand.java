package com.gym.payment.application.command;

import com.gym.payment.domain.PaymentStatus;
import com.gym.shared.error.DomainException;

import java.math.BigDecimal;
import java.util.Locale;

public record PaymentCallbackCommand(
        String provider,
        String providerTransactionId,
        String paymentCode,
        PaymentStatus status,
        BigDecimal amount,
        String currency
) {
    public static PaymentCallbackCommand from(
            String provider,
            String providerTransactionId,
            String paymentCode,
            String status,
            BigDecimal amount,
            String currency
    ) {
        String normalizedProvider = required(provider).toUpperCase(Locale.ROOT);
        String normalizedTransactionId = required(providerTransactionId);
        String normalizedPaymentCode = required(paymentCode);
        String normalizedCurrency = required(currency).toUpperCase(Locale.ROOT);
        if (normalizedProvider.length() > 40
                || normalizedTransactionId.length() > 100
                || normalizedPaymentCode.length() > 30
                || !normalizedCurrency.matches("^[A-Z]{3}$")
                || amount == null) {
            throw invalid();
        }
        PaymentStatus callbackStatus;
        try {
            callbackStatus = PaymentStatus.valueOf(required(status).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw invalid();
        }
        if (callbackStatus != PaymentStatus.PAID
                && callbackStatus != PaymentStatus.FAILED
                && callbackStatus != PaymentStatus.EXPIRED) {
            throw invalid();
        }
        return new PaymentCallbackCommand(
                normalizedProvider,
                normalizedTransactionId,
                normalizedPaymentCode,
                callbackStatus,
                amount,
                normalizedCurrency
        );
    }

    private static String required(String value) {
        if (value == null || value.isBlank()) {
            throw invalid();
        }
        return value.trim();
    }

    private static DomainException invalid() {
        return DomainException.validation("Invalid payment callback");
    }
}
