package com.gym.promotion.adapter.in.rest.admin.request;

public record ChangeCouponStatusRequest(
        String status,
        String authorizationBranchCode
) {
}
