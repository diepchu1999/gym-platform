package com.gym.groupclass.domain;

import com.gym.shared.error.DomainException;

import java.util.EnumSet;
import java.util.Set;

public final class ClassSessionTransitionPolicy {
    private static final Set<ClassSessionStatus> STARTABLE = EnumSet.of(
            ClassSessionStatus.OPEN_FOR_BOOKING,
            ClassSessionStatus.FULL
    );
    private static final Set<ClassSessionStatus> CANCELLABLE = EnumSet.of(
            ClassSessionStatus.SCHEDULED,
            ClassSessionStatus.OPEN_FOR_BOOKING,
            ClassSessionStatus.FULL
    );

    private ClassSessionTransitionPolicy() {
    }

    public static void requireCanOpen(ClassSessionStatus current) {
        require(current == ClassSessionStatus.SCHEDULED, current, ClassSessionStatus.OPEN_FOR_BOOKING);
    }

    public static void requireCanStart(ClassSessionStatus current) {
        require(STARTABLE.contains(current), current, ClassSessionStatus.ONGOING);
    }

    public static void requireCanComplete(ClassSessionStatus current) {
        require(current == ClassSessionStatus.ONGOING, current, ClassSessionStatus.COMPLETED);
    }

    public static void requireCanCancel(ClassSessionStatus current) {
        require(CANCELLABLE.contains(current), current, ClassSessionStatus.CANCELLED);
    }

    private static void require(
            boolean allowed,
            ClassSessionStatus current,
            ClassSessionStatus target
    ) {
        if (!allowed) {
            throw DomainException.conflict(
                    "Class session cannot transition from " + current + " to " + target
            );
        }
    }
}
