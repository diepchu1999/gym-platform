package com.gym.payment.adapter.in.rest.admin.request;

import java.util.List;

public record CreateInventorySaleRequest(
        String memberCode,
        String branchCode,
        List<Item> items,
        String couponCode
) {
    public record Item(String productSku, Integer quantity) {
    }
}
