package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.ProductType;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReadProductPort {
    Optional<ProductSource> findBySku(String sku);

    List<ProductSource> findBySkus(Collection<String> skus);

    List<ProductSource> findByIds(Collection<Long> ids);

    PageResponse<ProductSource> search(SearchCriteria criteria);

    record SearchCriteria(
            String keyword,
            ProductType productType,
            Boolean active,
            Boolean trackBatch,
            int pageIndex,
            int size
    ) {
    }

    record ProductSource(
            long id,
            String sku,
            String name,
            String category,
            ProductType productType,
            Long partnerId,
            String partnerCode,
            String partnerName,
            BigDecimal price,
            String currency,
            boolean trackBatch,
            boolean active,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }
}
