package com.gym.payment.adapter.in.rest.admin.request;

public record CreateClassPassPurchaseRequest(
        String memberCode,
        String branchCode,
        String packagePlanCode,
        Integer quantity,
        String couponCode
) {
}
