package com.gym.inventory.application.query;

import com.gym.inventory.domain.ProductType;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchInventoryStockQuery(
        String branchCode,
        String keyword,
        ProductType productType,
        Boolean lowStock,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchInventoryStockQuery from(
            String branchCode,
            String keyword,
            String productType,
            Boolean lowStock,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchInventoryStockQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(ProductType.class, "productType", productType),
                lowStock,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
