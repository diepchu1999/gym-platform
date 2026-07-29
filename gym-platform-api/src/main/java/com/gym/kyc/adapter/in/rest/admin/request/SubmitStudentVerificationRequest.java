package com.gym.kyc.adapter.in.rest.admin.request;

public record SubmitStudentVerificationRequest(
        String schoolName,
        String studentCardImageKey
) {
}
