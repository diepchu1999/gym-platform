package com.gym.rating.api;

public record SubmitPtRatingRequest(
        String bookingCode,
        String memberCode,
        String trainerCode,
        int rating,
        String comment
) {
}
