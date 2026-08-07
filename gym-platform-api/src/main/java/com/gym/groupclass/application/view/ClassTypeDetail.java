package com.gym.groupclass.application.view;

import java.time.OffsetDateTime;

public record ClassTypeDetail(
        String code,
        String name,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
