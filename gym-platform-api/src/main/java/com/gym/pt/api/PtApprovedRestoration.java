package com.gym.pt.api;

import java.time.OffsetDateTime;

public interface PtApprovedRestoration {
    RestorationResult restore(long bookingId, OffsetDateTime restoredAt);

    record RestorationResult(boolean restored, boolean alreadyRestored) {
    }
}
