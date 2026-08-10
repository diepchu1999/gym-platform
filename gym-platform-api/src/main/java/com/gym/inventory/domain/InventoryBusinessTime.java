package com.gym.inventory.domain;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

public final class InventoryBusinessTime {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private InventoryBusinessTime() {
    }

    public static LocalDate today(Clock clock) {
        return LocalDate.now(clock.withZone(BUSINESS_ZONE));
    }
}
