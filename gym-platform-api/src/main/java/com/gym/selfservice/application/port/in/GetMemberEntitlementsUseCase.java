package com.gym.selfservice.application.port.in;

import com.gym.selfservice.application.view.MemberEntitlementsView;

@FunctionalInterface
public interface GetMemberEntitlementsUseCase {
    MemberEntitlementsView handle(String keycloakUserId);
}
