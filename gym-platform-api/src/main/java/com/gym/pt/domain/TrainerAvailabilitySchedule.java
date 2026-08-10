package com.gym.pt.domain;

import com.gym.shared.error.DomainException;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class TrainerAvailabilitySchedule {
    private static final Comparator<TrainerAvailabilityWindow> ORDER = Comparator
            .comparingInt(TrainerAvailabilityWindow::dayOfWeek)
            .thenComparing(TrainerAvailabilityWindow::startTime)
            .thenComparing(TrainerAvailabilityWindow::endTime);

    private TrainerAvailabilitySchedule() {
    }

    public static List<TrainerAvailabilityWindow> normalize(
            List<TrainerAvailabilityWindow> windows
    ) {
        if (windows == null) {
            throw DomainException.validation("availability is required");
        }
        if (windows.stream().anyMatch(Objects::isNull)) {
            throw DomainException.validation("availability must not contain null entries");
        }
        List<TrainerAvailabilityWindow> sorted = windows.stream()
                .sorted(ORDER)
                .toList();
        for (int index = 1; index < sorted.size(); index++) {
            TrainerAvailabilityWindow previous = sorted.get(index - 1);
            TrainerAvailabilityWindow current = sorted.get(index);
            if (previous.dayOfWeek() == current.dayOfWeek()
                    && current.startTime().isBefore(previous.endTime())) {
                throw DomainException.validation(
                        "PT availability windows must not overlap on dayOfWeek "
                                + current.dayOfWeek()
                );
            }
        }
        return List.copyOf(sorted);
    }
}
