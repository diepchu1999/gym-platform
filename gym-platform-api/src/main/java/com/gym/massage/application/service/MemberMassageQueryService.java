package com.gym.massage.application.service;

import com.gym.massage.api.MassageBookingEnrichmentDirectory;
import com.gym.massage.api.MassageBookingEnrichmentRef;
import com.gym.massage.api.MemberMassageEntitlementDirectory;
import com.gym.massage.api.MemberMassageEntitlementRef;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.domain.MassageQuotaWeek;
import com.gym.membership.api.MassageEntitlementRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
class MemberMassageQueryService implements MassageBookingEnrichmentDirectory,
        MemberMassageEntitlementDirectory {
    private final ReadMassagePort readPort;
    private final com.gym.membership.api.MassageEntitlementDirectory membershipEntitlement;

    MemberMassageQueryService(
            ReadMassagePort readPort,
            com.gym.membership.api.MassageEntitlementDirectory membershipEntitlement
    ) {
        this.readPort = readPort;
        this.membershipEntitlement = membershipEntitlement;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MassageBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        return readPort.findBookingRefsByBookingIds(bookingIds);
    }

    @Override
    @Transactional(readOnly = true)
    public MemberMassageEntitlementRef findCurrent(
            long memberId,
            java.time.OffsetDateTime at
    ) {
        java.time.LocalDate weekStart = MassageQuotaWeek.fromBookingStart(at);
        MassageEntitlementRef current = membershipEntitlement
                .findMassageEntitlement(memberId, at);
        ReadMassagePort.WeeklyUsageSource stored = readPort
                .findWeeklyUsage(memberId, weekStart)
                .orElse(new ReadMassagePort.WeeklyUsageSource(
                        0,
                        memberId,
                        weekStart,
                        0,
                        0
                ));
        int total = Math.max(stored.totalFreeCount(), current.freeSessionsPerWeek());
        return new MemberMassageEntitlementRef(
                current.vip(),
                weekStart,
                total,
                stored.freeUsedCount(),
                Math.max(0, total - stored.freeUsedCount())
        );
    }
}
