package com.gym.member.adapter.in.rest.admin.response;

import com.gym.member.application.view.MemberAccountProvisioningResult;

public record MemberAccountProvisioningResponse(
        String memberCode,
        MemberAccountProvisioningResult.Outcome outcome,
        MemberAccountProvisioningResult.SetupEmailStatus setupEmailStatus
) {
    public static MemberAccountProvisioningResponse fromDomain(MemberAccountProvisioningResult result) {
        return new MemberAccountProvisioningResponse(
                result.memberCode(),
                result.outcome(),
                result.setupEmailStatus()
        );
    }
}
