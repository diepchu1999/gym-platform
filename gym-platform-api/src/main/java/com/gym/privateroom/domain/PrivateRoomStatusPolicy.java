package com.gym.privateroom.domain;

import com.gym.shared.error.DomainException;

import java.util.EnumSet;

public final class PrivateRoomStatusPolicy {
    private static final EnumSet<PrivateRoomStatus> MAINTENANCE_SOURCES = EnumSet.of(
            PrivateRoomStatus.AVAILABLE,
            PrivateRoomStatus.CLEANING
    );
    private static final EnumSet<PrivateRoomStatus> CLOSED_SOURCES = EnumSet.of(
            PrivateRoomStatus.AVAILABLE,
            PrivateRoomStatus.CLEANING,
            PrivateRoomStatus.MAINTENANCE
    );
    private static final EnumSet<PrivateRoomStatus> REOPEN_SOURCES = EnumSet.of(
            PrivateRoomStatus.MAINTENANCE,
            PrivateRoomStatus.CLOSED
    );

    private PrivateRoomStatusPolicy() {
    }

    public static void requireCanEnterMaintenance(PrivateRoomStatus current) {
        requireSource(current, MAINTENANCE_SOURCES, "enter maintenance");
    }

    public static void requireCanClose(PrivateRoomStatus current) {
        requireSource(current, CLOSED_SOURCES, "close");
    }

    public static void requireCanReopen(PrivateRoomStatus current) {
        requireSource(current, REOPEN_SOURCES, "reopen");
    }

    public static void requireCanCompleteCleaning(PrivateRoomStatus current) {
        requireSource(
                current,
                EnumSet.of(PrivateRoomStatus.CLEANING),
                "complete cleaning"
        );
    }

    public static boolean blocksFutureBooking(PrivateRoomStatus status) {
        return status == PrivateRoomStatus.MAINTENANCE
                || status == PrivateRoomStatus.CLOSED;
    }

    private static void requireSource(
            PrivateRoomStatus current,
            EnumSet<PrivateRoomStatus> allowed,
            String action
    ) {
        if (current == null || !allowed.contains(current)) {
            throw DomainException.conflict(
                    "Private room cannot " + action + " from status " + current
            );
        }
    }
}
