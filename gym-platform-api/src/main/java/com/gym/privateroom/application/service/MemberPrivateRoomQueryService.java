package com.gym.privateroom.application.service;

import com.gym.privateroom.api.PrivateRoomBookingEnrichmentDirectory;
import com.gym.privateroom.api.PrivateRoomBookingEnrichmentRef;
import com.gym.privateroom.api.MemberPrivateRoomEntitlementDirectory;
import com.gym.privateroom.api.MemberPrivateRoomEntitlementRef;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.domain.PrivateRoomQuotaMonth;
import com.gym.membership.api.PrivateRoomEntitlementRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
class MemberPrivateRoomQueryService implements PrivateRoomBookingEnrichmentDirectory,
        MemberPrivateRoomEntitlementDirectory {
    private final ReadPrivateRoomPort readPort;
    private final com.gym.membership.api.PrivateRoomEntitlementDirectory membershipEntitlement;

    MemberPrivateRoomQueryService(
            ReadPrivateRoomPort readPort,
            com.gym.membership.api.PrivateRoomEntitlementDirectory membershipEntitlement
    ) {
        this.readPort = readPort;
        this.membershipEntitlement = membershipEntitlement;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrivateRoomBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        return readPort.findBookingRefsByBookingIds(bookingIds);
    }

    @Override
    @Transactional(readOnly = true)
    public MemberPrivateRoomEntitlementRef findCurrent(
            long memberId,
            java.time.OffsetDateTime at
    ) {
        java.time.LocalDate month = PrivateRoomQuotaMonth.fromBookingStart(at);
        PrivateRoomEntitlementRef current = membershipEntitlement
                .findPrivateRoomEntitlement(memberId, at);
        ReadPrivateRoomPort.QuotaSource stored = readPort.findQuota(memberId, month)
                .orElse(new ReadPrivateRoomPort.QuotaSource(0, 0, 0));
        int total = Math.max(stored.totalMinutes(), current.minutesPerMonth());
        int remaining = Math.max(0, total - stored.usedMinutes() - stored.reservedMinutes());
        return new MemberPrivateRoomEntitlementRef(
                current.vip(),
                month,
                total,
                stored.usedMinutes(),
                stored.reservedMinutes(),
                remaining
        );
    }
}
