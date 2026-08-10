package com.gym.inventory.application.query;

import com.gym.inventory.domain.StockMovementType;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchStockMovementsQuery(
        String branchCode,
        String productSku,
        StockMovementType movementType,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchStockMovementsQuery from(
            String branchCode,
            String productSku,
            String movementType,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchStockMovementsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(productSku),
                Enums.parseStrict(StockMovementType.class, "movementType", movementType),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
