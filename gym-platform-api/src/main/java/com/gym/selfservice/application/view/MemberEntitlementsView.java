package com.gym.selfservice.application.view;

import com.gym.groupclass.api.MemberClassPassEntitlementRef;
import com.gym.massage.api.MemberMassageEntitlementRef;
import com.gym.privateroom.api.MemberPrivateRoomEntitlementRef;
import com.gym.pt.api.MemberPtPassEntitlementRef;

import java.util.List;

public record MemberEntitlementsView(
        List<MemberClassPassEntitlementRef> groupClassPasses,
        List<MemberPtPassEntitlementRef> ptSessionPasses,
        MemberPrivateRoomEntitlementRef privateRoomQuota,
        MemberMassageEntitlementRef massageQuota
) {
}
