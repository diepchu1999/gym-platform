package com.gym.rating.api;

import java.time.OffsetDateTime;

public record PtRatingRef(
        String bookingCode,
        String memberCode,
        String trainerCode,
        int rating,
        String comment,
        boolean authorVisibleToSubject,
        OffsetDateTime createdAt
) {
}
