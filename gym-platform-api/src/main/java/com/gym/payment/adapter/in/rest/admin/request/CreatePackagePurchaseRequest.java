package com.gym.payment.adapter.in.rest.admin.request;

public record CreatePackagePurchaseRequest(
        String memberCode,
        String branchCode,
        String packagePlanCode,
        Integer quantity,
        String couponCode
) {
}
