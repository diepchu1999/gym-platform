package com.gym.identity.application.port.out;

import java.util.UUID;

public interface MemberIdentityProviderPort {
    UUID ensureMemberUser(String memberCode, String normalizedPhone, String email);

    void requestInitialCredentialSetup(UUID keycloakUserId);
}
