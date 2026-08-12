package com.gym.groupclass.api;

import java.time.OffsetDateTime;

public interface GroupClassApprovedRestoration {
    RestorationResult restore(long bookingId, OffsetDateTime restoredAt);

    record RestorationResult(boolean restored, boolean alreadyRestored) {
    }
}
