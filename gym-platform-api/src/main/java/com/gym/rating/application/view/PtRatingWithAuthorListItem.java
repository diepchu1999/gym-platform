package com.gym.rating.application.view;

import java.time.OffsetDateTime;

public record PtRatingWithAuthorListItem(
        String bookingCode,
        String trainerCode,
        int rating,
        String comment,
        RatingAuthorView author,
        OffsetDateTime createdAt
) {
}
