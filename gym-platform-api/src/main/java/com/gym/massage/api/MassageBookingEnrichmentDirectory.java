package com.gym.massage.api;

import java.util.Collection;
import java.util.List;

public interface MassageBookingEnrichmentDirectory {
    /** Does not verify ownership; callers must supply booking IDs already scoped to the member. */
    List<MassageBookingEnrichmentRef> findBookingRefsByBookingIds(Collection<Long> bookingIds);
}
