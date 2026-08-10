package com.gym.groupclass.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClassPassEligibilityPolicyTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse(
            "2026-08-06T10:00:00+07:00"
    );

    @Test
    void acceptsActivePassWithinTimeAndClassScope() {
        assertDoesNotThrow(() -> ClassPassEligibilityPolicy.requireConsumable(
                pass(1, 10L, NOW.minusDays(1), NOW.plusDays(1), ClassPassStatus.ACTIVE),
                2L,
                10L,
                NOW
        ));
        assertDoesNotThrow(() -> ClassPassEligibilityPolicy.requireConsumable(
                pass(1, null, null, null, ClassPassStatus.ACTIVE),
                2L,
                99L,
                NOW
        ));
    }

    @Test
    void rejectsPassWithoutRemainingSessions() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> ClassPassEligibilityPolicy.requireConsumable(
                        pass(0, null, null, null, ClassPassStatus.ACTIVE),
                        2L,
                        10L,
                        NOW
                )
        );

        assertEquals("Class pass has no remaining sessions", exception.getMessage());
    }

    @Test
    void rejectsExpiredPassAtTheExclusiveEndBoundary() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> ClassPassEligibilityPolicy.requireConsumable(
                        pass(1, null, NOW.minusDays(2), NOW, ClassPassStatus.ACTIVE),
                        2L,
                        10L,
                        NOW
                )
        );

        assertEquals("Class pass has expired", exception.getMessage());
    }

    @Test
    void rejectsPassScopedToAnotherClassType() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> ClassPassEligibilityPolicy.requireConsumable(
                        pass(1, 11L, null, null, ClassPassStatus.ACTIVE),
                        2L,
                        10L,
                        NOW
                )
        );

        assertEquals("Class pass does not cover this class type", exception.getMessage());
    }

    private static ClassPass pass(
            int remaining,
            Long classTypeScope,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            ClassPassStatus status
    ) {
        return new ClassPass(
                1L,
                "GCP-000001",
                2L,
                classTypeScope,
                10,
                remaining,
                validFrom,
                validTo,
                status
        );
    }
}
