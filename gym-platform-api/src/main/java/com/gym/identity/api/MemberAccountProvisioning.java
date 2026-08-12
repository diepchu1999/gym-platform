package com.gym.identity.api;

import java.util.UUID;

public interface MemberAccountProvisioning {
    UserAccountRef ensureMemberAccount(String memberCode, String normalizedPhone, String email);

    void requestInitialCredentialSetup(UUID keycloakUserId);
}
