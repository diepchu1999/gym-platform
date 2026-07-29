package com.gym.kyc.application.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

@Component
class IdentityNumberHasher {
    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] secretKey;

    IdentityNumberHasher(@Value("${kyc.identity-pepper}") String pepper) {
        if (pepper == null || pepper.isBlank()) {
            throw new IllegalStateException("KYC_IDENTITY_PEPPER must be configured");
        }
        this.secretKey = pepper.getBytes(StandardCharsets.UTF_8);
    }

    String hash(String normalizedIdentityNumber) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secretKey, ALGORITHM));
            return HexFormat.of().formatHex(
                    mac.doFinal(normalizedIdentityNumber.getBytes(StandardCharsets.UTF_8))
            );
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is not available", exception);
        }
    }
}
