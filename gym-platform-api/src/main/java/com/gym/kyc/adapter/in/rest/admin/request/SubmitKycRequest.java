package com.gym.kyc.adapter.in.rest.admin.request;

public record SubmitKycRequest(
        String identityNumber,
        String frontImageKey,
        String backImageKey
) {
}
