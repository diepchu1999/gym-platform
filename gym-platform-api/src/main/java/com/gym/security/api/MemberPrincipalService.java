package com.gym.security.api;

public interface MemberPrincipalService {
    MemberPrincipalRef resolveMemberPrincipal(String keycloakUserId);
}
