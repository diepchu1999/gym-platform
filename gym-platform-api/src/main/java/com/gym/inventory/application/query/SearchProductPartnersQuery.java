package com.gym.inventory.application.query;

import com.gym.inventory.domain.ProductPartnerType;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchProductPartnersQuery(
        String branchCode,
        String keyword,
        ProductPartnerType type,
        Boolean active,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchProductPartnersQuery from(
            String branchCode,
            String keyword,
            String type,
            Boolean active,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchProductPartnersQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(ProductPartnerType.class, "type", type),
                active,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
