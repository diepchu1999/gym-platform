package com.gym.selfservice.application.service;

import com.gym.groupclass.api.MemberClassPassEntitlementDirectory;
import com.gym.massage.api.MemberMassageEntitlementDirectory;
import com.gym.privateroom.api.MemberPrivateRoomEntitlementDirectory;
import com.gym.pt.api.MemberPtPassEntitlementDirectory;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.security.api.MemberPrincipalService;
import com.gym.selfservice.application.port.in.GetMemberEntitlementsUseCase;
import com.gym.selfservice.application.view.MemberEntitlementsView;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class MemberEntitlementsQueryService implements GetMemberEntitlementsUseCase {
    private final MemberPrincipalService principalService;
    private final MemberClassPassEntitlementDirectory groupClassDirectory;
    private final MemberPtPassEntitlementDirectory ptDirectory;
    private final MemberPrivateRoomEntitlementDirectory privateRoomDirectory;
    private final MemberMassageEntitlementDirectory massageDirectory;
    private final Clock clock;

    MemberEntitlementsQueryService(
            MemberPrincipalService principalService,
            MemberClassPassEntitlementDirectory groupClassDirectory,
            MemberPtPassEntitlementDirectory ptDirectory,
            MemberPrivateRoomEntitlementDirectory privateRoomDirectory,
            MemberMassageEntitlementDirectory massageDirectory,
            Clock clock
    ) {
        this.principalService = principalService;
        this.groupClassDirectory = groupClassDirectory;
        this.ptDirectory = ptDirectory;
        this.privateRoomDirectory = privateRoomDirectory;
        this.massageDirectory = massageDirectory;
        this.clock = clock;
    }

    @Override
    public MemberEntitlementsView handle(String keycloakUserId) {
        MemberPrincipalRef principal = principalService.resolveMemberPrincipal(keycloakUserId);
        OffsetDateTime now = OffsetDateTime.now(clock);
        return new MemberEntitlementsView(
                groupClassDirectory.findActive(principal.id(), now),
                ptDirectory.findActive(principal.id(), now),
                privateRoomDirectory.findCurrent(principal.id(), now),
                massageDirectory.findCurrent(principal.id(), now)
        );
    }
}
