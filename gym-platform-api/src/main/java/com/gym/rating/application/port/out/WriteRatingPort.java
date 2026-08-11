package com.gym.rating.application.port.out;

public interface WriteRatingPort {
    ReadRatingPort.RatingSource insertPtRating(NewPtRating rating);

    record NewPtRating(
            long trainerId,
            long authorMemberId,
            long bookingId,
            long branchId,
            int rating,
            String comment,
            boolean authorVisibleToSubject
    ) {
    }
}
