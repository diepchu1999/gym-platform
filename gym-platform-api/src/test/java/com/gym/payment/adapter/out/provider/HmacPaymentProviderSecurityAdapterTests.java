package com.gym.payment.adapter.out.provider;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HmacPaymentProviderSecurityAdapterTests {
    private static final String SECRET = "mock-provider-test-secret";
    private static final Instant NOW = Instant.parse("2026-08-03T10:00:00Z");
    private static final String TIMESTAMP = Long.toString(NOW.getEpochSecond());

    private final HmacPaymentProviderSecurityAdapter adapter =
            new HmacPaymentProviderSecurityAdapter(
                    SECRET,
                    Duration.ofMinutes(5),
                    Clock.fixed(NOW, ZoneOffset.UTC)
            );

    @Test
    void verifiesTheExactRawBytes() {
        byte[] rawBody = "{\"paymentCode\":\"PAY-000001\"}"
                .getBytes(StandardCharsets.UTF_8);
        byte[] semanticallySameBody = "{ \"paymentCode\" : \"PAY-000001\" }"
                .getBytes(StandardCharsets.UTF_8);
        String signature = sign(TIMESTAMP, rawBody);

        assertDoesNotThrow(() -> adapter.verifyCallback(
                "mock",
                TIMESTAMP,
                signature,
                rawBody
        ));
        assertThrows(
                DomainException.class,
                () -> adapter.verifyCallback(
                        "MOCK",
                        TIMESTAMP,
                        signature,
                        semanticallySameBody
                )
        );
    }

    @Test
    void rejectsExpiredTimestampAndUnknownProvider() {
        byte[] rawBody = "{}".getBytes(StandardCharsets.UTF_8);
        String expiredTimestamp = Long.toString(NOW.minusSeconds(301).getEpochSecond());

        assertThrows(
                DomainException.class,
                () -> adapter.verifyCallback(
                        "MOCK",
                        expiredTimestamp,
                        sign(expiredTimestamp, rawBody),
                        rawBody
                )
        );
        assertThrows(
                DomainException.class,
                () -> adapter.verifyCallback(
                        "UNKNOWN",
                        TIMESTAMP,
                        sign(TIMESTAMP, rawBody),
                        rawBody
                )
        );
    }

    private static String sign(String timestamp, byte[] rawBody) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    SECRET.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));
            mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(mac.doFinal(rawBody));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
