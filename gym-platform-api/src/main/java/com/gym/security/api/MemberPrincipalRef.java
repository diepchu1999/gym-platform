package com.gym.security.api;

public record MemberPrincipalRef(
        long id,
        String code,
        long homeBranchId,
        String status
) {
}
