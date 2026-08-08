package com.gym.inventory.application.query;

import com.gym.inventory.domain.StockTransferStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchStockTransfersQuery(
        String branchCode,
        String productSku,
        StockTransferStatus status,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchStockTransfersQuery from(
            String branchCode,
            String productSku,
            String status,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchStockTransfersQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(productSku),
                Enums.parseStrict(StockTransferStatus.class, "status", status),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
