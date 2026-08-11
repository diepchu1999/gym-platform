package com.gym.rating.adapter.in.rest.admin.response;

import com.gym.rating.application.view.PtRatingWithAuthorListItem;

import java.time.OffsetDateTime;

public record PtRatingWithAuthorResponse(
        String bookingCode,
        String trainerCode,
        int rating,
        String comment,
        RatingAuthorResponse author,
        OffsetDateTime createdAt
) {
    public static PtRatingWithAuthorResponse fromDomain(
            PtRatingWithAuthorListItem source
    ) {
        return new PtRatingWithAuthorResponse(
                source.bookingCode(),
                source.trainerCode(),
                source.rating(),
                source.comment(),
                RatingAuthorResponse.fromDomain(source.author()),
                source.createdAt()
        );
    }
}
