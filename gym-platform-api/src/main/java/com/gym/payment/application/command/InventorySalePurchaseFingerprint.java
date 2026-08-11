package com.gym.payment.application.command;

import com.gym.inventory.api.InventorySaleType;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

final class InventorySalePurchaseFingerprint {
    private InventorySalePurchaseFingerprint() {
    }

    static String hash(
            String memberCode,
            String branchCode,
            InventorySaleType saleType,
            List<CreateInventorySaleCommand.Item> items,
            String couponCode
    ) {
        StringBuilder canonical = new StringBuilder()
                .append(field("memberCode", memberCode))
                .append(field("branchCode", branchCode))
                .append(field("saleType", saleType.name()))
                .append(field("couponCode", CouponCodes.fingerprintValue(couponCode)));
        for (CreateInventorySaleCommand.Item item : items) {
            canonical.append(field("productSku", item.productSku()))
                    .append(field("quantity", Integer.toString(item.quantity())));
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static String field(String name, String value) {
        return name + ":" + value.length() + ":" + value + "\n";
    }
}
