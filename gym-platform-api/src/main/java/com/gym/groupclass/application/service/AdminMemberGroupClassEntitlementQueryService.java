package com.gym.groupclass.application.service;

import com.gym.groupclass.api.MemberClassPassEntitlementDirectory;
import com.gym.groupclass.application.port.in.GetMemberGroupClassEntitlementsUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.query.GetMemberGroupClassEntitlementsQuery;
import com.gym.groupclass.application.view.MemberGroupClassEntitlements;
import com.gym.kyc.api.KycDirectory;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class AdminMemberGroupClassEntitlementQueryService
        implements GetMemberGroupClassEntitlementsUseCase {
    private final BranchAuthorizationService authorizationService;
    private final MemberDirectory memberDirectory;
    private final MemberClassPassEntitlementDirectory entitlementDirectory;
    private final KycDirectory kycDirectory;
    private final ReadGroupClassPort readPort;
    private final Clock clock;

    AdminMemberGroupClassEntitlementQueryService(
            BranchAuthorizationService authorizationService,
            MemberDirectory memberDirectory,
            MemberClassPassEntitlementDirectory entitlementDirectory,
            KycDirectory kycDirectory,
            ReadGroupClassPort readPort,
            Clock clock
    ) {
        this.authorizationService = authorizationService;
        this.memberDirectory = memberDirectory;
        this.entitlementDirectory = entitlementDirectory;
        this.kycDirectory = kycDirectory;
        this.readPort = readPort;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public MemberGroupClassEntitlements handle(
            GetMemberGroupClassEntitlementsQuery query
    ) {
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                query.branchCode(),
                SecurityPermission.BOOKING_MANAGE
        );
        MemberRef member = memberDirectory.findRefByCode(query.memberCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found: " + query.memberCode()
                ));
        OffsetDateTime now = OffsetDateTime.now(clock);
        boolean trialActive = kycDirectory.isTrialActive(member.id(), now);
        boolean trialUsed = trialActive
                && readPort.existsUnrestoredTrialEntitlement(member.id());
        return new MemberGroupClassEntitlements(
                member.code(),
                now,
                entitlementDirectory.findActive(member.id(), now),
                new MemberGroupClassEntitlements.TrialEntitlement(
                        trialStatus(trialActive, trialUsed),
                        trialActive && !trialUsed ? 1 : 0
                )
        );
    }

    private static String trialStatus(boolean active, boolean used) {
        if (!active) {
            return "INACTIVE";
        }
        return used ? "USED" : "AVAILABLE";
    }
}
