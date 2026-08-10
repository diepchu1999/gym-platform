package com.gym.inventory.application.query;

import com.gym.inventory.domain.ProductType;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchProductsQuery(
        String branchCode,
        String keyword,
        ProductType productType,
        Boolean active,
        Boolean trackBatch,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchProductsQuery from(
            String branchCode,
            String keyword,
            String productType,
            Boolean active,
            Boolean trackBatch,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchProductsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(ProductType.class, "productType", productType),
                active,
                trackBatch,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
