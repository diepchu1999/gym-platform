package com.gym.massage.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MassageAvailabilityWindowTests {
    @Test
    void interpretsRecurringTimesInTheBusinessTimeZone() {
        MassageAvailabilityWindow window = MassageAvailabilityWindow.from(
                1,
                "09:00",
                "12:30"
        );

        assertEquals("Asia/Ho_Chi_Minh", MassageAvailabilityWindow.BUSINESS_TIME_ZONE.getId());
        assertEquals(LocalTime.of(9, 0), window.startTime());
        assertEquals(LocalTime.of(12, 30), window.endTime());
    }

    @Test
    void permitsAdjacentWindows() {
        List<MassageAvailabilityWindow> normalized = MassageAvailabilitySchedule.normalize(
                List.of(
                        new MassageAvailabilityWindow(
                                2,
                                LocalTime.of(13, 0),
                                LocalTime.of(17, 0)
                        ),
                        new MassageAvailabilityWindow(
                                2,
                                LocalTime.of(9, 0),
                                LocalTime.of(13, 0)
                        )
                )
        );

        assertEquals(LocalTime.of(9, 0), normalized.getFirst().startTime());
    }

    @Test
    void rejectsOverlappingWindowsOnTheSameDay() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> MassageAvailabilitySchedule.normalize(List.of(
                        new MassageAvailabilityWindow(
                                2,
                                LocalTime.of(9, 0),
                                LocalTime.of(13, 0)
                        ),
                        new MassageAvailabilityWindow(
                                2,
                                LocalTime.of(12, 59),
                                LocalTime.of(17, 0)
                        )
                ))
        );

        assertEquals(
                "Massage availability windows must not overlap on dayOfWeek 2",
                exception.getMessage()
        );
    }
}
