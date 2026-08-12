package com.gym.member.application.port.in;

import com.gym.member.application.view.MemberAccountProvisioningResult;

public interface ProvisionMemberAccountUseCase {
    MemberAccountProvisioningResult handle(String memberCode, String keycloakUserId);
}
