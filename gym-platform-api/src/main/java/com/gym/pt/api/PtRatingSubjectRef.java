package com.gym.pt.api;

public record PtRatingSubjectRef(
        long id,
        String code,
        long staffId,
        long branchId
) {
}
