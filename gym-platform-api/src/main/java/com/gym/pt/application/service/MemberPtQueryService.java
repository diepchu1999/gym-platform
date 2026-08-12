package com.gym.pt.application.service;

import com.gym.pt.api.PtBookingEnrichmentDirectory;
import com.gym.pt.api.PtBookingEnrichmentRef;
import com.gym.pt.api.MemberPtPassEntitlementDirectory;
import com.gym.pt.api.MemberPtPassEntitlementRef;
import com.gym.pt.application.port.out.ReadPtPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
class MemberPtQueryService implements PtBookingEnrichmentDirectory,
        MemberPtPassEntitlementDirectory {
    private final ReadPtPort readPort;

    MemberPtQueryService(ReadPtPort readPort) {
        this.readPort = readPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PtBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        return readPort.findBookingRefsByBookingIds(bookingIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberPtPassEntitlementRef> findActive(
            long memberId,
            java.time.OffsetDateTime at
    ) {
        return readPort.findActiveMemberPasses(memberId, at);
    }
}
