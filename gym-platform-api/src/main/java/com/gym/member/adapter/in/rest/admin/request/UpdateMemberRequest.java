package com.gym.member.adapter.in.rest.admin.request;

public record UpdateMemberRequest(
        String fullName,
        String phone,
        String email,
        String gender,
        String dateOfBirth,
        String homeBranchCode
) {
}
