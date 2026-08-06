package com.gym.booking.application.query;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SearchBookingsQueryTests {
    @Test
    void normalizesOptionalFiltersAndPaging() {
        SearchBookingsQuery query = SearchBookingsQuery.from(
                " HCM-Q1 ",
                "all",
                "PT",
                "CONFIRMED",
                "2026-08-06T08:00:00+07:00",
                "2026-08-07T08:00:00+07:00",
                "TRAINER",
                9L,
                "subject",
                null,
                null
        );

        assertEquals("HCM-Q1", query.branchCode());
        assertNull(query.memberCode());
        assertEquals(1, query.page());
        assertEquals(20, query.size());
        assertEquals(9L, query.resourceId());
    }

    @Test
    void rejectsIncompleteResourceFilter() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> SearchBookingsQuery.from(
                        "HCM-Q1", null, null, null, null, null,
                        "TRAINER", null, "subject", 1, 20
                )
        );

        assertEquals(
                "resourceType and resourceId must be provided together",
                exception.getMessage()
        );
    }

    @Test
    void rejectsInvertedTimeRange() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> SearchBookingsQuery.from(
                        "HCM-Q1", null, null, null,
                        "2026-08-07T08:00:00+07:00",
                        "2026-08-06T08:00:00+07:00",
                        null, null, "subject", 1, 20
                )
        );

        assertEquals("toTime must be after fromTime", exception.getMessage());
    }
}
