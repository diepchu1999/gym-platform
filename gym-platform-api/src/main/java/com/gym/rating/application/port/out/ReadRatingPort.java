package com.gym.rating.application.port.out;

import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;

public interface ReadRatingPort {
    PageResponse<RatingSource> searchPtRatings(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            Long trainerId,
            Integer rating,
            OffsetDateTime from,
            OffsetDateTime to,
            int pageIndex,
            int size
    ) {
    }

    record RatingSource(
            long id,
            long trainerId,
            long authorMemberId,
            long bookingId,
            int rating,
            String comment,
            boolean authorVisibleToSubject,
            OffsetDateTime createdAt
    ) {
    }
}
