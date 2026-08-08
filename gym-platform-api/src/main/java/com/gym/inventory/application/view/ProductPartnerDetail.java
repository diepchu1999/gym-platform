package com.gym.inventory.application.view;

import java.time.OffsetDateTime;

public record ProductPartnerDetail(
        String code,
        String name,
        String type,
        String contact,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
