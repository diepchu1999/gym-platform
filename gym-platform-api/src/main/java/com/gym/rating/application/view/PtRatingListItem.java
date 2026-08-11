package com.gym.rating.application.view;

import java.time.OffsetDateTime;

public record PtRatingListItem(
        String bookingCode,
        String trainerCode,
        int rating,
        String comment,
        OffsetDateTime createdAt
) {
}
