package com.gym.massage.domain;

import com.gym.shared.error.DomainException;

import java.util.EnumSet;

public final class MassageRoomStatusPolicy {
    private static final EnumSet<MassageRoomStatus> MAINTENANCE_SOURCES = EnumSet.of(
            MassageRoomStatus.AVAILABLE,
            MassageRoomStatus.CLEANING
    );
    private static final EnumSet<MassageRoomStatus> CLOSED_SOURCES = EnumSet.of(
            MassageRoomStatus.AVAILABLE,
            MassageRoomStatus.CLEANING,
            MassageRoomStatus.MAINTENANCE
    );
    private static final EnumSet<MassageRoomStatus> REOPEN_SOURCES = EnumSet.of(
            MassageRoomStatus.MAINTENANCE,
            MassageRoomStatus.CLOSED
    );

    private MassageRoomStatusPolicy() {
    }

    public static void requireCanEnterMaintenance(MassageRoomStatus current) {
        requireSource(current, MAINTENANCE_SOURCES, "enter maintenance");
    }

    public static void requireCanClose(MassageRoomStatus current) {
        requireSource(current, CLOSED_SOURCES, "close");
    }

    public static void requireCanReopen(MassageRoomStatus current) {
        requireSource(current, REOPEN_SOURCES, "reopen");
    }

    public static void requireCanCompleteCleaning(MassageRoomStatus current) {
        requireSource(current, EnumSet.of(MassageRoomStatus.CLEANING), "complete cleaning");
    }

    public static boolean blocksFutureBooking(MassageRoomStatus status) {
        return status == MassageRoomStatus.MAINTENANCE
                || status == MassageRoomStatus.CLOSED;
    }

    private static void requireSource(
            MassageRoomStatus current,
            EnumSet<MassageRoomStatus> allowed,
            String action
    ) {
        if (current == null || !allowed.contains(current)) {
            throw DomainException.conflict(
                    "Massage room cannot " + action + " from status " + current
            );
        }
    }
}
