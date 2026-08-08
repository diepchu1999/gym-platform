package com.gym.massage.domain;

import com.gym.shared.error.DomainException;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class MassageAvailabilitySchedule {
    private static final Comparator<MassageAvailabilityWindow> ORDER = Comparator
            .comparingInt(MassageAvailabilityWindow::dayOfWeek)
            .thenComparing(MassageAvailabilityWindow::startTime)
            .thenComparing(MassageAvailabilityWindow::endTime);

    private MassageAvailabilitySchedule() {
    }

    public static List<MassageAvailabilityWindow> normalize(
            List<MassageAvailabilityWindow> windows
    ) {
        if (windows == null) {
            throw DomainException.validation("availability is required");
        }
        if (windows.stream().anyMatch(Objects::isNull)) {
            throw DomainException.validation("availability must not contain null entries");
        }
        List<MassageAvailabilityWindow> sorted = windows.stream().sorted(ORDER).toList();
        for (int index = 1; index < sorted.size(); index++) {
            MassageAvailabilityWindow previous = sorted.get(index - 1);
            MassageAvailabilityWindow current = sorted.get(index);
            if (previous.dayOfWeek() == current.dayOfWeek()
                    && current.startTime().isBefore(previous.endTime())) {
                throw DomainException.validation(
                        "Massage availability windows must not overlap on dayOfWeek "
                                + current.dayOfWeek()
                );
            }
        }
        return List.copyOf(sorted);
    }
}
