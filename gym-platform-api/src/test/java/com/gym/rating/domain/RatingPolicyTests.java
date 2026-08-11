package com.gym.rating.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RatingPolicyTests {
    @Test
    void acceptsInclusiveScoreBoundary() {
        assertEquals(1, RatingPolicy.requireScore(1));
        assertEquals(5, RatingPolicy.requireScore(5));
    }

    @Test
    void rejectsScoreOutsideOneToFive() {
        assertThrows(DomainException.class, () -> RatingPolicy.requireScore(0));
        assertThrows(DomainException.class, () -> RatingPolicy.requireScore(6));
    }

    @Test
    void ptAuthorVisibilityIsAlwaysFalse() {
        assertFalse(RatingPolicy.authorVisibleToSubject(RatingSubjectType.PT));
    }
}
