package com.gym.payment.application.command;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class PackagePurchaseFingerprint {
    private PackagePurchaseFingerprint() {
    }

    static String hash(
            String memberCode,
            String branchCode,
            String packagePlanCode,
            int quantity,
            String couponCode
    ) {
        String canonical = field("memberCode", memberCode)
                + field("branchCode", branchCode)
                + field("packagePlanCode", packagePlanCode)
                + field("quantity", Integer.toString(quantity))
                + field("couponCode", CouponCodes.fingerprintValue(couponCode));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static String field(String name, String value) {
        return name + ":" + value.length() + ":" + value + "\n";
    }
}
