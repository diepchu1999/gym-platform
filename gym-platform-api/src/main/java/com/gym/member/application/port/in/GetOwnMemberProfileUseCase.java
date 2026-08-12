package com.gym.member.application.port.in;

import com.gym.member.application.view.OwnMemberProfile;

@FunctionalInterface
public interface GetOwnMemberProfileUseCase {
    OwnMemberProfile handle(String keycloakUserId);
}
