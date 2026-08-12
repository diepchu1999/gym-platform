package com.gym.groupclass.application.service;

import com.gym.groupclass.api.GroupClassBookingEnrichmentDirectory;
import com.gym.groupclass.api.GroupClassBookingEnrichmentRef;
import com.gym.groupclass.api.MemberClassPassEntitlementDirectory;
import com.gym.groupclass.api.MemberClassPassEntitlementRef;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

@Service
class MemberGroupClassQueryService implements GroupClassBookingEnrichmentDirectory,
        MemberClassPassEntitlementDirectory {
    private final ReadGroupClassPort readPort;

    MemberGroupClassQueryService(ReadGroupClassPort readPort) {
        this.readPort = readPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupClassBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    ) {
        return readPort.findBookingRefsByBookingIds(bookingIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberClassPassEntitlementRef> findActive(long memberId, OffsetDateTime at) {
        return readPort.findActiveMemberPasses(memberId, at);
    }
}
