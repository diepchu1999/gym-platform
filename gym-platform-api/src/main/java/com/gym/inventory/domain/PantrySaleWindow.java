package com.gym.inventory.domain;

import java.time.Instant;
import java.time.LocalTime;

public final class PantrySaleWindow {
    private static final LocalTime OPEN = LocalTime.of(6, 0);
    private static final LocalTime CLOSE = LocalTime.of(22, 0);

    private PantrySaleWindow() {
    }

    public static boolean isOpen(Instant instant) {
        LocalTime localTime = instant.atZone(InventoryBusinessTime.BUSINESS_ZONE)
                .toLocalTime();
        return !localTime.isBefore(OPEN) && localTime.isBefore(CLOSE);
    }
}
