package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.ProductPartnerDetail;

import java.time.OffsetDateTime;

public record ProductPartnerResponse(
        String code,
        String name,
        String type,
        String contact,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ProductPartnerResponse fromDomain(ProductPartnerDetail detail) {
        return new ProductPartnerResponse(
                detail.code(),
                detail.name(),
                detail.type(),
                detail.contact(),
                detail.active(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
