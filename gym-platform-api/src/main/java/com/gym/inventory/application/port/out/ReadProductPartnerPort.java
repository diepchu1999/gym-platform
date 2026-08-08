package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.ProductPartnerType;
import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface ReadProductPartnerPort {
    Optional<ProductPartnerSource> findPartnerByCode(String code);

    PageResponse<ProductPartnerSource> search(SearchCriteria criteria);

    record SearchCriteria(
            String keyword,
            ProductPartnerType type,
            Boolean active,
            int pageIndex,
            int size
    ) {
    }

    record ProductPartnerSource(
            long id,
            String code,
            String name,
            ProductPartnerType type,
            String contact,
            boolean active,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }
}
