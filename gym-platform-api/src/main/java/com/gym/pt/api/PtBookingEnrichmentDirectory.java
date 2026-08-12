package com.gym.pt.api;

import java.util.Collection;
import java.util.List;

public interface PtBookingEnrichmentDirectory {
    /** Does not verify ownership; callers must supply booking IDs already scoped to the member. */
    List<PtBookingEnrichmentRef> findBookingRefsByBookingIds(Collection<Long> bookingIds);
}
