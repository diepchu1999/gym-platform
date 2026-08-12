package com.gym.privateroom.api;

import java.util.Collection;
import java.util.List;

public interface PrivateRoomBookingEnrichmentDirectory {
    /** Does not verify ownership; callers must supply booking IDs already scoped to the member. */
    List<PrivateRoomBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    );
}
