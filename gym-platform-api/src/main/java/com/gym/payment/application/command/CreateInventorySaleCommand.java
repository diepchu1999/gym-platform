package com.gym.payment.application.command;

import com.gym.inventory.api.InventorySaleType;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record CreateInventorySaleCommand(
        String memberCode,
        String branchCode,
        InventorySaleType saleType,
        List<Item> items,
        String couponCode,
        String idempotencyKey,
        String requestFingerprint,
        String keycloakUserId
) {
    private static final int IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    public CreateInventorySaleCommand {
        items = List.copyOf(items);
    }

    public static CreateInventorySaleCommand from(
            String memberCode,
            String branchCode,
            InventorySaleType saleType,
            List<RawItem> items,
            String idempotencyKey,
            String keycloakUserId
    ) {
        return from(
                memberCode, branchCode, saleType, items,
                null, idempotencyKey, keycloakUserId
        );
    }

    public static CreateInventorySaleCommand from(
            String memberCode,
            String branchCode,
            InventorySaleType saleType,
            List<RawItem> items,
            String couponCode,
            String idempotencyKey,
            String keycloakUserId
    ) {
        String normalizedMemberCode = Validations.requireText(memberCode, "memberCode");
        String normalizedBranchCode = Validations.requireText(branchCode, "branchCode");
        if (saleType == null) {
            throw DomainException.validation("saleType is required");
        }
        if (items == null || items.isEmpty()) {
            throw DomainException.validation("items must not be empty");
        }
        Set<String> productSkus = new HashSet<>();
        List<Item> normalizedItems = items.stream()
                .map(item -> {
                    if (item == null) {
                        throw DomainException.validation("items must not contain null");
                    }
                    String productSku = Validations.requireText(
                            item.productSku(), "productSku"
                    );
                    int quantity = Validations.requirePositive(item.quantity(), "quantity");
                    if (!productSkus.add(productSku)) {
                        throw DomainException.validation(
                                "Duplicate productSku in sale: " + productSku
                        );
                    }
                    return new Item(productSku, quantity);
                })
                .sorted(java.util.Comparator.comparing(Item::productSku))
                .toList();
        String normalizedCouponCode = CouponCodes.normalizeOptional(couponCode);
        String normalizedIdempotencyKey = Validations.requireText(
                idempotencyKey, "Idempotency-Key"
        );
        if (normalizedIdempotencyKey.length() > IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw DomainException.validation(
                    "Idempotency-Key must not exceed 100 characters"
            );
        }
        return new CreateInventorySaleCommand(
                normalizedMemberCode,
                normalizedBranchCode,
                saleType,
                normalizedItems,
                normalizedCouponCode,
                normalizedIdempotencyKey,
                InventorySalePurchaseFingerprint.hash(
                        normalizedMemberCode,
                        normalizedBranchCode,
                        saleType,
                        normalizedItems,
                        normalizedCouponCode
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    public record RawItem(String productSku, Integer quantity) {
    }

    public record Item(String productSku, int quantity) {
    }
}
