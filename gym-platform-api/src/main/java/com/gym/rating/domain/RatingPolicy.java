package com.gym.rating.domain;

import com.gym.shared.error.DomainException;

public final class RatingPolicy {
    private RatingPolicy() {
    }

    public static int requireScore(int score) {
        if (score < 1 || score > 5) {
            throw DomainException.validation("rating must be between 1 and 5");
        }
        return score;
    }

    public static boolean authorVisibleToSubject(RatingSubjectType subjectType) {
        if (subjectType == null) {
            throw DomainException.validation("rating subjectType is required");
        }
        return false;
    }
}
