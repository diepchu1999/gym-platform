package com.gym.payment.adapter.out.provider;

import com.gym.payment.application.port.out.PaymentProviderSecurityPort;
import com.gym.shared.error.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

@Component
class HmacPaymentProviderSecurityAdapter implements PaymentProviderSecurityPort {
    private static final String HMAC_SHA_256 = "HmacSHA256";
    private static final String INVALID_SIGNATURE = "Invalid payment callback signature";

    private final Map<String, String> providerSecrets;
    private final Duration maxClockSkew;
    private final Clock clock;

    HmacPaymentProviderSecurityAdapter(
            @Value("${payment.providers.mock.secret:}") String mockSecret,
            @Value("${payment.callback.max-clock-skew:5m}") Duration maxClockSkew,
            Clock clock
    ) {
        this.providerSecrets = Map.of("MOCK", mockSecret);
        this.maxClockSkew = maxClockSkew;
        this.clock = clock;
    }

    @Override
    public void requireConfigured(String provider) {
        String secret = providerSecrets.get(normalizeProvider(provider));
        if (secret == null || secret.isBlank()) {
            throw DomainException.validation("Payment provider is not configured");
        }
    }

    @Override
    public void verifyCallback(
            String provider,
            String timestamp,
            String signature,
            byte[] rawBody
    ) {
        String secret = providerSecrets.get(normalizeProvider(provider));
        if (secret == null || secret.isBlank()
                || timestamp == null || signature == null || rawBody == null
                || !timestampIsFresh(timestamp)) {
            throw DomainException.unauthorized(INVALID_SIGNATURE);
        }

        byte[] suppliedSignature;
        try {
            suppliedSignature = HexFormat.of().parseHex(signature);
        } catch (IllegalArgumentException exception) {
            throw DomainException.unauthorized(INVALID_SIGNATURE);
        }
        byte[] expectedSignature = sign(secret, timestamp, rawBody);
        if (!MessageDigest.isEqual(expectedSignature, suppliedSignature)) {
            throw DomainException.unauthorized(INVALID_SIGNATURE);
        }
    }

    private boolean timestampIsFresh(String timestamp) {
        try {
            Instant sentAt = Instant.ofEpochSecond(Long.parseLong(timestamp));
            Duration skew = Duration.between(sentAt, clock.instant()).abs();
            return skew.compareTo(maxClockSkew) <= 0;
        } catch (NumberFormatException | DateTimeException | ArithmeticException exception) {
            return false;
        }
    }

    private static byte[] sign(String secret, String timestamp, byte[] rawBody) {
        byte[] prefix = (timestamp + ".").getBytes(StandardCharsets.UTF_8);
        byte[] message = new byte[prefix.length + rawBody.length];
        System.arraycopy(prefix, 0, message, 0, prefix.length);
        System.arraycopy(rawBody, 0, message, prefix.length, rawBody.length);
        try {
            Mac mac = Mac.getInstance(HMAC_SHA_256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA_256));
            return mac.doFinal(message);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
        }
    }

    private static String normalizeProvider(String provider) {
        return provider == null ? "" : provider.trim().toUpperCase(Locale.ROOT);
    }
}
