package com.gym.pt.api;

import java.time.OffsetDateTime;

public record CompletedPtSessionRef(
        long bookingId,
        String bookingCode,
        long memberId,
        long branchId,
        long trainerId,
        String trainerCode,
        OffsetDateTime completedAt
) {
}
