package com.gym.pt.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainerAvailabilityWindowTests {
    @Test
    void acceptsExactPtServiceHourBoundaries() {
        TrainerAvailabilityWindow window = assertDoesNotThrow(
                () -> TrainerAvailabilityWindow.from(1, "06:00", "22:00")
        );

        assertEquals(LocalTime.of(6, 0), window.startTime());
        assertEquals(LocalTime.of(22, 0), window.endTime());
        assertEquals(
                "Asia/Ho_Chi_Minh",
                TrainerAvailabilityWindow.BUSINESS_TIME_ZONE.getId()
        );
    }

    @Test
    void rejectsAvailabilityOutsidePtServiceHours() {
        DomainException beforeOpening = assertThrows(
                DomainException.class,
                () -> TrainerAvailabilityWindow.from(1, "05:59", "07:00")
        );
        DomainException afterClosing = assertThrows(
                DomainException.class,
                () -> TrainerAvailabilityWindow.from(1, "21:00", "22:01")
        );

        assertEquals(
                "PT availability must stay within 06:00-22:00 Asia/Ho_Chi_Minh",
                beforeOpening.getMessage()
        );
        assertEquals(beforeOpening.getMessage(), afterClosing.getMessage());
    }

    @Test
    void rejectsOverlappingWindowsOnTheSameDay() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> TrainerAvailabilitySchedule.normalize(List.of(
                        TrainerAvailabilityWindow.from(2, "08:00", "10:00"),
                        TrainerAvailabilityWindow.from(2, "09:30", "11:00")
                ))
        );

        assertEquals(
                "PT availability windows must not overlap on dayOfWeek 2",
                exception.getMessage()
        );
    }

    @Test
    void acceptsAdjacentWindowsAndSortsTheSchedule() {
        List<TrainerAvailabilityWindow> schedule =
                TrainerAvailabilitySchedule.normalize(List.of(
                        TrainerAvailabilityWindow.from(2, "10:00", "12:00"),
                        TrainerAvailabilityWindow.from(1, "08:00", "09:00"),
                        TrainerAvailabilityWindow.from(2, "08:00", "10:00")
                ));

        assertEquals(1, schedule.getFirst().dayOfWeek());
        assertEquals(LocalTime.of(8, 0), schedule.get(1).startTime());
        assertEquals(LocalTime.of(10, 0), schedule.get(2).startTime());
    }
}
