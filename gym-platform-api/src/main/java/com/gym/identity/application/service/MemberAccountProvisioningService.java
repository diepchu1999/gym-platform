package com.gym.identity.application.service;

import com.gym.identity.api.MemberAccountProvisioning;
import com.gym.identity.api.UserAccountRef;
import com.gym.identity.application.port.out.MemberIdentityProviderPort;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
class MemberAccountProvisioningService implements MemberAccountProvisioning {
    private static final String MEMBER_ACCOUNT_TYPE = "MEMBER";
    private static final String ACTIVE_ACCOUNT_STATUS = "ACTIVE";

    private final MemberIdentityProviderPort identityProviderPort;
    private final MemberAccountPersistenceTransaction persistenceTransaction;

    MemberAccountProvisioningService(
            MemberIdentityProviderPort identityProviderPort,
            MemberAccountPersistenceTransaction persistenceTransaction
    ) {
        this.identityProviderPort = identityProviderPort;
        this.persistenceTransaction = persistenceTransaction;
    }

    @Override
    public UserAccountRef ensureMemberAccount(
            String memberCode,
            String normalizedPhone,
            String email
    ) {
        String requiredMemberCode = Validations.requireText(memberCode, "memberCode");
        String requiredPhone = Validations.requirePhone(normalizedPhone);
        String requiredEmail = requireEmail(email);
        UUID keycloakUserId = identityProviderPort.ensureMemberUser(
                requiredMemberCode,
                requiredPhone,
                requiredEmail
        );

        UserAccountRef account = persistenceTransaction.ensure(
                keycloakUserId,
                requiredPhone,
                requiredEmail
        );
        requireCompatibleMemberAccount(account, requiredPhone, requiredEmail);
        return account;
    }

    @Override
    public void requestInitialCredentialSetup(UUID keycloakUserId) {
        identityProviderPort.requestInitialCredentialSetup(
                Validations.requireNonNull(keycloakUserId, "keycloakUserId")
        );
    }

    private static String requireEmail(String email) {
        String normalized = Validations.requireText(email, "email").toLowerCase(Locale.ROOT);
        if (!normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw DomainException.validation("email is invalid");
        }
        return normalized;
    }

    private static void requireCompatibleMemberAccount(
            UserAccountRef account,
            String expectedUsername,
            String expectedEmail
    ) {
        if (!MEMBER_ACCOUNT_TYPE.equals(account.accountType())) {
            throw DomainException.conflict("Keycloak user is already linked to a non-member account");
        }
        if (!ACTIVE_ACCOUNT_STATUS.equals(account.status())) {
            throw DomainException.conflict("Member user account is not active");
        }
        if (!expectedUsername.equals(account.username())
                || account.email() == null
                || !expectedEmail.equalsIgnoreCase(account.email())) {
            throw DomainException.conflict("Member login identifiers do not match the linked user account");
        }
    }
}
