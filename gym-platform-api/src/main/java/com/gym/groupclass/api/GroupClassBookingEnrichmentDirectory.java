package com.gym.groupclass.api;

import java.util.Collection;
import java.util.List;

public interface GroupClassBookingEnrichmentDirectory {
    /** Does not verify ownership; callers must supply booking IDs already scoped to the member. */
    List<GroupClassBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    );
}
