package com.gym.rating.adapter.in.rest.admin.response;

import com.gym.rating.application.view.PtRatingListItem;

import java.time.OffsetDateTime;

public record PtRatingResponse(
        String bookingCode,
        String trainerCode,
        int rating,
        String comment,
        OffsetDateTime createdAt
) {
    public static PtRatingResponse fromDomain(PtRatingListItem source) {
        return new PtRatingResponse(
                source.bookingCode(),
                source.trainerCode(),
                source.rating(),
                source.comment(),
                source.createdAt()
        );
    }
}
