package com.gym.payment.adapter.in.rest.admin.request;

public record CreatePtSessionPurchaseRequest(
        String memberCode,
        String branchCode,
        String packagePlanCode,
        Integer quantity,
        String couponCode
) {
}
