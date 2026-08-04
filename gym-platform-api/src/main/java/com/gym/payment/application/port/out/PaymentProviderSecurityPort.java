package com.gym.payment.application.port.out;

public interface PaymentProviderSecurityPort {
    void requireConfigured(String provider);

    void verifyCallback(
            String provider,
            String timestamp,
            String signature,
            byte[] rawBody
    );
}
