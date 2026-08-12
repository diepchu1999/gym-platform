package com.gym.security.application.service;

import com.gym.identity.api.UserAccountDirectory;
import com.gym.identity.api.UserAccountRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.security.api.MemberPrincipalService;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
class MemberPrincipalApplicationService implements MemberPrincipalService {
    private static final String MEMBER_ACCOUNT_TYPE = "MEMBER";
    private static final String ACTIVE_ACCOUNT_STATUS = "ACTIVE";

    private final UserAccountDirectory userAccountDirectory;
    private final MemberDirectory memberDirectory;

    MemberPrincipalApplicationService(
            UserAccountDirectory userAccountDirectory,
            MemberDirectory memberDirectory
    ) {
        this.userAccountDirectory = userAccountDirectory;
        this.memberDirectory = memberDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public MemberPrincipalRef resolveMemberPrincipal(String keycloakUserId) {
        UUID subject = parseSubject(keycloakUserId);
        UserAccountRef account = userAccountDirectory.findByKeycloakUserId(subject)
                .orElseThrow(MemberPrincipalApplicationService::memberAccountUnavailable);
        if (!MEMBER_ACCOUNT_TYPE.equals(account.accountType())
                || !ACTIVE_ACCOUNT_STATUS.equals(account.status())) {
            throw memberAccountUnavailable();
        }

        MemberRef member = memberDirectory.findRefByUserAccountId(account.id())
                .orElseThrow(MemberPrincipalApplicationService::memberAccountUnavailable);
        return new MemberPrincipalRef(
                member.id(),
                member.code(),
                member.homeBranchId(),
                member.status().name()
        );
    }

    private static UUID parseSubject(String keycloakUserId) {
        String value = Validations.requireText(keycloakUserId, "keycloakUserId");
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw memberAccountUnavailable();
        }
    }

    private static DomainException memberAccountUnavailable() {
        return DomainException.unauthorized("Member account is not available");
    }
}
