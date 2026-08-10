package com.gym.inventory.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Validations;

public record SearchProductBatchesQuery(
        String branchCode,
        String productSku,
        Boolean expired,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchProductBatchesQuery from(
            String branchCode,
            String productSku,
            Boolean expired,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchProductBatchesQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(productSku),
                expired,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
