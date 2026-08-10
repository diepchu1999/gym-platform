package com.gym.payment.application.command;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class PrivateRoomPurchaseFingerprint {
    private PrivateRoomPurchaseFingerprint() {
    }

    static String hash(String bookingCode) {
        String canonical = "bookingCode:" + bookingCode.length() + ":" + bookingCode + "\n";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
