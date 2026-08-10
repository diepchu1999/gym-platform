package com.gym.inventory.application.query;

import com.gym.inventory.domain.PurchaseOrderStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchPurchaseOrdersQuery(
        String branchCode,
        String keyword,
        PurchaseOrderStatus status,
        String partnerCode,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchPurchaseOrdersQuery from(
            String branchCode,
            String keyword,
            String status,
            String partnerCode,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchPurchaseOrdersQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(PurchaseOrderStatus.class, "status", status),
                QueryParams.filterOrNull(partnerCode),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
