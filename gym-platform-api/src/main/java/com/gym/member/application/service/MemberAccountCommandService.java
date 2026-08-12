package com.gym.member.application.service;

import com.gym.identity.api.MemberAccountProvisioning;
import com.gym.identity.api.UserAccountRef;
import com.gym.member.application.port.in.ProvisionMemberAccountUseCase;
import com.gym.member.application.view.MemberAccountProvisioningResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class MemberAccountCommandService implements ProvisionMemberAccountUseCase {
    private static final Logger LOGGER = LoggerFactory.getLogger(MemberAccountCommandService.class);

    private final MemberAccountAccessService accessService;
    private final MemberAccountLinkTransaction linkTransaction;
    private final MemberAccountProvisioning accountProvisioning;

    MemberAccountCommandService(
            MemberAccountAccessService accessService,
            MemberAccountLinkTransaction linkTransaction,
            MemberAccountProvisioning accountProvisioning
    ) {
        this.accessService = accessService;
        this.linkTransaction = linkTransaction;
        this.accountProvisioning = accountProvisioning;
    }

    @Override
    public MemberAccountProvisioningResult handle(String memberCode, String keycloakUserId) {
        MemberAccountAccessService.ProvisioningTarget target = accessService.authorize(
                memberCode,
                keycloakUserId
        );
        UserAccountRef account = accountProvisioning.ensureMemberAccount(
                target.memberCode(),
                target.phone(),
                target.email()
        );
        MemberAccountLinkTransaction.LinkResult linked = linkTransaction.link(
                target.memberCode(),
                keycloakUserId,
                account
        );
        MemberAccountProvisioningResult.SetupEmailStatus emailStatus = requestSetupEmail(linked);
        return new MemberAccountProvisioningResult(
                linked.memberCode(),
                linked.newlyLinked()
                        ? MemberAccountProvisioningResult.Outcome.PROVISIONED
                        : MemberAccountProvisioningResult.Outcome.REINVITED,
                emailStatus
        );
    }

    private MemberAccountProvisioningResult.SetupEmailStatus requestSetupEmail(
            MemberAccountLinkTransaction.LinkResult linked
    ) {
        try {
            accountProvisioning.requestInitialCredentialSetup(linked.keycloakUserId());
            return MemberAccountProvisioningResult.SetupEmailStatus.REQUESTED;
        } catch (RuntimeException exception) {
            LOGGER.warn(
                    "Member account {} is linked but its setup email requires retry: {}",
                    linked.memberCode(),
                    exception.getMessage()
            );
            return MemberAccountProvisioningResult.SetupEmailStatus.RETRY_REQUIRED;
        }
    }
}
