package com.gym.inventory.adapter.in.rest.admin.request;

public record CreateProductPartnerRequest(
        String branchCode,
        String name,
        String type,
        String contact
) {
}
